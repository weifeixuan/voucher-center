package com.example.voucher.module.template.service.dto;

import java.util.List;

/** 模板草稿输入。 */
public record TemplateDraftCommand(
        String templateCode,
        String templateName,
        String bizModelCode,
        String eventTypeCode,
        Long acctBookId,
        String voucherWord,
        Object matchConditions,
        Integer priority,
        String summaryTemplate,
        List<TemplateRuleCommand> rules) {
}
