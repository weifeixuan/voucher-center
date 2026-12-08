package com.example.voucher.module.push.domain;

import java.time.LocalDateTime;

/** 推送任务监控视图。 */
public record PushTaskView(Long id, Long voucherId, String voucherNo, String bookCode,
                           PushTaskStatus status, int attemptCount, LocalDateTime nextRetryTime,
                           String extVoucherNo, String extVoucherId, String errorCode,
                           String errorMsg, LocalDateTime lastAttemptTime, LocalDateTime pushTime) {
}
