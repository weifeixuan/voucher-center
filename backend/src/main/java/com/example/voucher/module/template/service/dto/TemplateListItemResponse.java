package com.example.voucher.module.template.service.dto;

/** 模板列表项。 */
public record TemplateListItemResponse(
        Long id,
        String templateCode,
        String templateName,
        Integer version,
        String bizModelCode,
        String bizModelDesc,
        String eventTypeCode,
        String eventTypeDesc,
        Long acctBookId,
        String voucherWord,
        Integer priority,
        String summaryTemplate,
        String status) {
}
