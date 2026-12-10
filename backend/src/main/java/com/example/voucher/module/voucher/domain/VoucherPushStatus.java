package com.example.voucher.module.voucher.domain;

import java.time.LocalDateTime;

/** 凭证关联的推送摘要。 */
public record VoucherPushStatus(
        String status,
        Integer attemptCount,
        String extVoucherNo,
        String errorMsg,
        LocalDateTime pushTime) {
}
