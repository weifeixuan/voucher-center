package com.example.voucher.module.push.service;

import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.config.PushProperties;
import com.example.voucher.module.push.domain.PushDecision;
import com.example.voucher.module.push.domain.PushGatewayPort;
import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.PushRetryPolicy;
import com.example.voucher.module.push.domain.PushRetryPolicyPort;
import com.example.voucher.module.push.domain.PushTask;
import com.example.voucher.module.push.domain.PushTaskExecutionUseCase;
import com.example.voucher.module.push.domain.PushTaskStatus;
import com.example.voucher.module.push.domain.PushTaskView;
import com.example.voucher.module.push.domain.PushVoucherSource;
import com.example.voucher.module.push.domain.PushVoucherSourcePort;
import com.example.voucher.module.push.service.dto.PushTaskResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 推送任务的应用编排。 */
@Service
public class PushTaskApplicationService {

    private static final Logger log = LoggerFactory.getLogger(PushTaskApplicationService.class);
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String VOUCHER_NOT_FOUND = "VOUCHER_NOT_FOUND";
    private static final String PAYLOAD_ERROR = "PAYLOAD_ERROR";
    private static final String PUSH_EXCEPTION = "PUSH_EXCEPTION";
    private static final String RETRY_EXHAUSTED = "RETRY_EXHAUSTED";

    private final PushTaskClaimService claimService;
    private final PushTaskResultService resultService;
    private final PushVoucherSourcePort voucherSourcePort;
    private final PushGatewayPort gatewayPort;
    private final PushRetryPolicyPort retryPolicyPort;
    private final PushTaskExecutionUseCase executionUseCase;
    private final PushProperties properties;
    private final ObjectMapper objectMapper;

    public PushTaskApplicationService(PushTaskClaimService claimService,
                                      PushTaskResultService resultService,
                                      PushVoucherSourcePort voucherSourcePort,
                                      PushGatewayPort gatewayPort,
                                      PushRetryPolicyPort retryPolicyPort,
                                      PushTaskExecutionUseCase executionUseCase,
                                      PushProperties properties,
                                      ObjectMapper objectMapper) {
        this.claimService = claimService;
        this.resultService = resultService;
        this.voucherSourcePort = voucherSourcePort;
        this.gatewayPort = gatewayPort;
        this.retryPolicyPort = retryPolicyPort;
        this.executionUseCase = executionUseCase;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /** 领取并执行一批到期任务 */
    public int dispatchDueTasks() {
        List<PushTask> tasks = claimService.claimDue(properties.batchSize());
        for (PushTask task : tasks) {
            try {
                execute(task);
            } catch (RuntimeException e) {
                log.error("推送任务执行失败：{}", task.id(), e);
            }
        }
        return tasks.size();
    }

    /** 回收超时的 PUSHING 任务 */
    public int recoverTimedOutTasks() {
        return claimService.recoverTimedOut(properties.timeoutSeconds());
    }

    /** 查询当前租户的推送任务 */
    public PageResult<PushTaskResponse> listTasks(String status, String bookCode, String voucherNo,
                                                  Integer page, Integer size) {
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);
        String normalizedStatus = normalizeStatus(status);
        List<PushTaskResponse> items = claimService.listTasks(normalizedStatus, bookCode, voucherNo,
                        (pageNo - 1) * pageSize, pageSize).stream()
                .map(this::toResponse)
                .toList();
        long total = claimService.countTasks(normalizedStatus, bookCode, voucherNo);
        return new PageResult<>(items, total, pageNo, pageSize);
    }

    /** 人工重试失败任务 */
    public void retryTask(Long taskId) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "缺少租户上下文");
        }
        PushTask task = claimService.findTask(tenantId, taskId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND,
                        "推送任务不存在：" + taskId));
        if (!task.status().canManualRetry()) {
            throw new BizException(ErrorCode.INVALID_STATE,
                    "只有失败的推送任务可以重试：" + task.status());
        }
        claimService.resetForRetry(tenantId, taskId);
    }

    private void execute(PushTask task) {
        Optional<PushVoucherSource> source;
        try {
            source = voucherSourcePort.load(task.tenantId(), task.voucherId(), task.requestNo());
        } catch (RuntimeException e) {
            resultService.recordFailed(task, PushResult.fail(PUSH_EXCEPTION, e.getMessage()),
                    null, null);
            return;
        }
        if (source.isEmpty()) {
            resultService.recordFailed(task, PushResult.fail(VOUCHER_NOT_FOUND,
                    "推送任务关联的凭证不存在：" + task.voucherId()), null, null);
            return;
        }

        String requestPayload = writeJson(source.get().request());
        PushRetryPolicy policy = retryPolicyPort.forBook(source.get().bookCode());
        if (policy.exceedsAttemptBudget(task.attemptCount())) {
            resultService.recordFailed(task, PushResult.fail(RETRY_EXHAUSTED,
                    "推送尝试次数已超过重试预算"), requestPayload, null);
            return;
        }
        PushResult result = push(source.get());
        String responsePayload = writeJson(result);
        PushDecision decision = executionUseCase.decide(task, result, policy, LocalDateTime.now());
        if (decision.status() == PushTaskStatus.SUCCESS) {
            resultService.recordSuccess(task, result, requestPayload, responsePayload);
            return;
        }
        if (decision.status() == PushTaskStatus.PENDING) {
            resultService.recordPendingRetry(task, result, decision.nextRetryTime(),
                    requestPayload, responsePayload);
            return;
        }
        resultService.recordFailed(task, result, requestPayload, responsePayload);
    }

    private PushResult push(PushVoucherSource source) {
        try {
            return gatewayPort.push(source.platform(), source.request());
        } catch (BizException e) {
            if (e.errorCode() == ErrorCode.PLATFORM_NOT_SUPPORTED) {
                return PushResult.failPermanent(e.errorCode().code(), e.getMessage());
            }
            return PushResult.fail(e.errorCode().code(), e.getMessage());
        } catch (RuntimeException e) {
            return PushResult.fail(PUSH_EXCEPTION, e.getMessage());
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PushTaskStatus.valueOf(status).name();
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "无效的推送任务状态：" + status);
        }
    }

    private int normalizePage(Integer page) {
        if (page == null) {
            return 1;
        }
        if (page < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "page 必须大于等于 1");
        }
        return page;
    }

    private int normalizeSize(Integer size) {
        if (size == null) {
            return DEFAULT_PAGE_SIZE;
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "size 必须在 1 到 100 之间");
        }
        return size;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{\"errorCode\":\"" + PAYLOAD_ERROR + "\",\"errorMsg\":\"报文序列化失败\"}";
        }
    }

    private PushTaskResponse toResponse(PushTaskView view) {
        return new PushTaskResponse(view.id(), view.voucherId(), view.voucherNo(), view.bookCode(),
                view.status().name(), view.attemptCount(), view.nextRetryTime(),
                view.extVoucherNo(), view.extVoucherId(), view.errorCode(), view.errorMsg(),
                view.lastAttemptTime(), view.pushTime());
    }
}
