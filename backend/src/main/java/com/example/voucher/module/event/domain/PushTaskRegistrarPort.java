package com.example.voucher.module.event.domain;

/** 事件用例创建推送任务的端口。 */
public interface PushTaskRegistrarPort {

    void registerPending(long tenantId, long voucherId, String requestNo);
}
