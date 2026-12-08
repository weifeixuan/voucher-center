package com.example.voucher.module.event.domain;

/** 事件处理使用的租户和账套上下文。 */
public record TenantBookContext(long tenantId, long bookId) {
}
