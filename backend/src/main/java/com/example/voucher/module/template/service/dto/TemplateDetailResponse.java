package com.example.voucher.module.template.service.dto;

import java.util.List;

/** 模板详情。 */
public record TemplateDetailResponse(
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
        String matchConditions,
        Integer priority,
        String summaryTemplate,
        String status,
        List<TemplateRuleResponse> rules) {
}
