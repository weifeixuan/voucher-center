package com.example.voucher.module.push.infrastructure;

import com.example.voucher.module.push.domain.PushResult;
import com.example.voucher.module.push.domain.PushTask;
import com.example.voucher.module.push.domain.PushTaskStatus;
import com.example.voucher.module.push.domain.PushTaskStore;
import com.example.voucher.module.push.domain.PushTaskView;
import com.example.voucher.module.push.infrastructure.entity.PushTaskRow;
import com.example.voucher.module.push.infrastructure.entity.PushTaskViewRow;
import com.example.voucher.module.push.infrastructure.mapper.PushTaskMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 推送任务的数据库适配器。 */
@Component
public class DbPushTaskRepository implements PushTaskStore {

    private final PushTaskMapper mapper;

    public DbPushTaskRepository(PushTaskMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<PushTask> claimDue(int limit) {
        return mapper.findDue(limit).stream()
                .map(this::claim)
                .toList();
    }

    @Override
    public void markSuccess(PushTask task, PushResult result, String requestPayload,
                            String responsePayload) {
        mapper.markSuccess(task.id(), requestPayload, responsePayload,
                result.voucherNo(), result.voucherId());
    }

    @Override
    public void markPendingRetry(PushTask task, PushResult result, LocalDateTime nextRetryTime,
                                 String requestPayload, String responsePayload) {
        mapper.markPendingRetry(task.id(), requestPayload, responsePayload, nextRetryTime,
                result.errorCode(), result.errorMessage());
    }

    @Override
    public void markFailed(PushTask task, PushResult result, String requestPayload,
                           String responsePayload) {
        mapper.markFailed(task.id(), requestPayload, responsePayload,
                result.errorCode(), result.errorMessage());
    }

    @Override
    public int recoverTimedOut(int timeoutSeconds) {
        return mapper.recoverTimedOut(timeoutSeconds);
    }

    @Override
    public Optional<PushTask> findTask(Long tenantId, Long taskId) {
        return Optional.ofNullable(mapper.findTask(tenantId, taskId)).map(this::toTask);
    }

    @Override
    public List<PushTaskView> findTasks(String status, String bookCode, String voucherNo,
                                        int offset, int size) {
        return mapper.findViews(status, bookCode, voucherNo, offset, size).stream()
                .map(this::toView)
                .toList();
    }

    @Override
    public long countTasks(String status, String bookCode, String voucherNo) {
        return mapper.countViews(status, bookCode, voucherNo);
    }

    @Override
    public void resetForRetry(Long tenantId, Long taskId) {
        mapper.resetForRetry(tenantId, taskId);
    }

    private PushTask claim(PushTaskRow row) {
        mapper.markPushing(row.getId());
        int attemptCount = row.getAttemptCount() == null ? 1 : row.getAttemptCount() + 1;
        return new PushTask(row.getId(), row.getTenantId(), row.getVoucherId(), row.getRequestNo(),
                PushTaskStatus.PUSHING, attemptCount, null, row.getExtVoucherNo(),
                row.getExtVoucherId(), row.getErrorCode(), row.getErrorMsg(),
                LocalDateTime.now(), row.getPushTime());
    }

    private PushTask toTask(PushTaskRow row) {
        return new PushTask(row.getId(), row.getTenantId(), row.getVoucherId(), row.getRequestNo(),
                PushTaskStatus.valueOf(row.getStatus()), row.getAttemptCount() == null ? 0 : row.getAttemptCount(),
                row.getNextRetryTime(), row.getExtVoucherNo(), row.getExtVoucherId(),
                row.getErrorCode(), row.getErrorMsg(), row.getLastAttemptTime(), row.getPushTime());
    }

    private PushTaskView toView(PushTaskViewRow row) {
        return new PushTaskView(row.getId(), row.getVoucherId(), row.getVoucherNo(), row.getBookCode(),
                PushTaskStatus.valueOf(row.getStatus()), row.getAttemptCount() == null ? 0 : row.getAttemptCount(),
                row.getNextRetryTime(), row.getExtVoucherNo(), row.getExtVoucherId(),
                row.getErrorCode(), row.getErrorMsg(), row.getLastAttemptTime(), row.getPushTime());
    }
}
