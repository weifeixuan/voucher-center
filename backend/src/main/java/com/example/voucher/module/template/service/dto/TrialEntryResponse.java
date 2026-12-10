package com.example.voucher.module.template.service.dto;

import java.math.BigDecimal;

/** 试算生成的分录。 */
public record TrialEntryResponse(
        int lineNo,
        String side,
        String accountCode,
        String accountName,
        BigDecimal amount,
        String ruleCode,
        String summary) {
}
