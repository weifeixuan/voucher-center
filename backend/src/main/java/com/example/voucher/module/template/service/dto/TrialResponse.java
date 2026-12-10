package com.example.voucher.module.template.service.dto;

import java.math.BigDecimal;
import java.util.List;

/** 模板试算结果。 */
public record TrialResponse(
        String status,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        List<TrialEntryResponse> entries,
        String reason) {

    public TrialResponse {
        entries = entries == null ? List.of() : List.copyOf(entries);
    }
}
