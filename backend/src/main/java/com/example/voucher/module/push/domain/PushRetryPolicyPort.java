package com.example.voucher.module.push.domain;

/** 读取账套重试策略的端口。 */
public interface PushRetryPolicyPort {

    PushRetryPolicy forBook(String bookCode);
}
