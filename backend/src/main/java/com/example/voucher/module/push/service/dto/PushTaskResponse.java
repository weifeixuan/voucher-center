package com.example.voucher.module.push.service.dto;

import java.time.LocalDateTime;

/** 推送任务查询响应。 */
public record PushTaskResponse(Long id, Long voucherId, String voucherNo, String bookCode,
                               String status, int attemptCount, LocalDateTime nextRetryTime,
                               String extVoucherNo, String extVoucherId, String errorCode,
                               String errorMsg, LocalDateTime lastAttemptTime,
                               LocalDateTime pushTime) {
}
