package com.example.voucher.module.template.service.dto;

import java.math.BigDecimal;

/** 模板分录规则。 */
public record TemplateRuleResponse(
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
        String assistMapping,
        String summaryTemplate,
        boolean skipIfZero) {
}
