package com.example.voucher.module.voucher.service;

import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.voucher.domain.VoucherPushStatus;
import com.example.voucher.module.voucher.domain.VoucherPushStatusPort;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherDetailRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherEntryRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherListRow;
import com.example.voucher.module.voucher.infrastructure.mapper.VoucherMapper;
import com.example.voucher.module.voucher.service.dto.VoucherDetailResponse;
import com.example.voucher.module.voucher.service.dto.VoucherListItemResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 凭证只读查询。 */
@Service
public class VoucherQueryApplicationService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final VoucherMapper voucherMapper;
    private final VoucherPushStatusPort pushStatusPort;
    private final ObjectMapper objectMapper;

    public VoucherQueryApplicationService(VoucherMapper voucherMapper,
                                          VoucherPushStatusPort pushStatusPort,
                                          ObjectMapper objectMapper) {
        this.voucherMapper = voucherMapper;
        this.pushStatusPort = pushStatusPort;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<VoucherListItemResponse> list(String bookCode, String voucherNo,
                                                    String status, LocalDate postingDateFrom,
                                                    LocalDate postingDateTo, Integer page,
                                                    Integer size) {
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);
        List<VoucherListRow> rows = voucherMapper.findPage(bookCode, voucherNo, status,
                postingDateFrom, postingDateTo, (pageNo - 1) * pageSize, pageSize);
        long total = voucherMapper.countPage(bookCode, voucherNo, status, postingDateFrom,
                postingDateTo);
        Map<Long, VoucherPushStatus> pushes = loadPushes(rows);
        List<VoucherListItemResponse> items = rows.stream()
                .map(row -> toItem(row, pushes.get(row.getId())))
                .toList();
        return new PageResult<>(items, total, pageNo, pageSize);
    }

    @Transactional(readOnly = true)
    public VoucherDetailResponse detail(Long id) {
        VoucherDetailRow row = voucherMapper.findDetailById(id);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "凭证不存在：" + id);
        }
        Long tenantId = requireTenantId();
        VoucherPushStatus push = pushStatusPort.findByVoucherIds(tenantId, List.of(id)).get(id);
        List<VoucherDetailResponse.EntryView> entries = voucherMapper.findEntries(tenantId, id)
                .stream().map(this::toEntry).toList();
        return new VoucherDetailResponse(row.getId(), row.getVoucherNo(), row.getBookCode(),
                row.getVoucherWord(), row.getPostingDate(), row.getTotalDebit(),
                row.getTotalCredit(), row.getEntryCount(), row.getStatus(), row.getSummary(),
                Boolean.TRUE.equals(row.getReversal()), row.getEventId(), row.getTemplateId(),
                row.getSourceType(), row.getMaker(), entries,
                push == null ? null : push.status(),
                push == null ? null : push.attemptCount(),
                push == null ? null : push.extVoucherNo(),
                push == null ? null : push.errorMsg(),
                push == null ? null : push.pushTime(),
                row.getCreateTime(), row.getUpdateTime());
    }

    private Map<Long, VoucherPushStatus> loadPushes(List<VoucherListRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = rows.stream().map(VoucherListRow::getId).toList();
        return pushStatusPort.findByVoucherIds(requireTenantId(), ids);
    }

    private VoucherListItemResponse toItem(VoucherListRow row, VoucherPushStatus push) {
        return new VoucherListItemResponse(row.getId(), row.getVoucherNo(), row.getBookCode(),
                row.getVoucherWord(), row.getPostingDate(), row.getTotalDebit(),
                row.getTotalCredit(), row.getEntryCount(), row.getStatus(), row.getSummary(),
                Boolean.TRUE.equals(row.getReversal()),
                push == null ? null : push.status(),
                push == null ? null : push.extVoucherNo(),
                push == null ? null : push.errorMsg(), row.getCreateTime());
    }

    private VoucherDetailResponse.EntryView toEntry(VoucherEntryRow row) {
        return new VoucherDetailResponse.EntryView(row.getLineNo(), row.getSummary(),
                row.getAccountCode(), row.getAccountName(), row.getSide(), row.getAmount(),
                row.getRuleCode(), readAssists(row.getAssistJson()));
    }

    private List<VoucherDetailResponse.AssistView> readAssists(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "凭证辅助核算解析失败");
        }
    }

    private Long requireTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "缺少租户上下文");
        }
        return tenantId;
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
}
