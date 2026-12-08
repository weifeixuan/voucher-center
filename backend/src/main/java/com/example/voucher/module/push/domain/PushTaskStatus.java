package com.example.voucher.module.push.domain;

/** 推送任务状态。 */
public enum PushTaskStatus {

    PENDING,
    PUSHING,
    SUCCESS,
    FAILED,
    CANCELED;

    /** 是否允许人工重试 */
    public boolean canManualRetry() {
        return this == FAILED;
    }
}
