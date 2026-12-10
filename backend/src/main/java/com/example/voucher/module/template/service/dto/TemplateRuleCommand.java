package com.example.voucher.module.template.service.dto;

import java.math.BigDecimal;

/** 模板分录规则输入。 */
public record TemplateRuleCommand(
        String ruleCode,
        Integer lineNo,
        String side,
        String subjectSourceType,
        String accountCode,
        String routeDimCode,
        String amountSourceType,
        String amountItemCode,
        BigDecimal ratio,
        BigDecimal fixedAmount,
        Object assistMapping,
        String summaryTemplate,
        Boolean skipIfZero) {
}
