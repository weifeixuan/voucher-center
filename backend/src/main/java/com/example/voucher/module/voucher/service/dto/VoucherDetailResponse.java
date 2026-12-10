package com.example.voucher.module.voucher.service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 凭证详情。 */
public record VoucherDetailResponse(
        Long id,
        String voucherNo,
        String bookCode,
        String voucherWord,
        LocalDate postingDate,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        Integer entryCount,
        String status,
        String summary,
        boolean reversal,
        Long eventId,
        Long templateId,
        String sourceType,
        String maker,
        List<EntryView> entries,
        String pushStatus,
        Integer pushAttemptCount,
        String extVoucherNo,
        String pushErrorMsg,
        LocalDateTime pushTime,
        LocalDateTime createTime,
        LocalDateTime updateTime) {

    public record EntryView(
            Integer lineNo,
            String summary,
            String accountCode,
            String accountName,
            String side,
            BigDecimal amount,
            String ruleCode,
            List<AssistView> assists) {
    }

    public record AssistView(String type, String code, String name) {
    }
}
