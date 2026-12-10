package com.example.voucher.module.voucher.service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 凭证列表项。 */
public record VoucherListItemResponse(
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
        String pushStatus,
        String extVoucherNo,
        String errorMsg,
        LocalDateTime createTime) {
}
