package com.example.voucher.module.event.service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 事件详情。 */
public record EventDetailResponse(
        Long id,
        String sourceSystem,
        String sourceEventNo,
        String bizModel,
        String bizModelDesc,
        String eventType,
        String eventTypeDesc,
        String bookCode,
        LocalDate bizDate,
        String docType,
        String docNo,
        String status,
        Long matchedTemplateId,
        String voucherNo,
        String errorMsg,
        List<AmountView> amounts,
        List<DimensionView> dimensions,
        String rawPayload,
        LocalDateTime createTime,
        LocalDateTime updateTime) {

    public record AmountView(String item, BigDecimal amount) {
    }

    public record DimensionView(String code, String valueCode, String valueName) {
    }
}
