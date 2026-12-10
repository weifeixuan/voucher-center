package com.example.voucher.module.event.service.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 事件列表项。 */
public record EventListItemResponse(
        Long id,
        String sourceSystem,
        String sourceEventNo,
        String bizModel,
        String bizModelDesc,
        String eventType,
        String eventTypeDesc,
        String bookCode,
        LocalDate bizDate,
        String status,
        Long matchedTemplateId,
        String voucherNo,
        String errorMsg,
        LocalDateTime createTime) {
}
