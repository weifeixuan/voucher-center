package com.example.voucher.module.event.domain;

/** 事件用例获取并校验租户、账套的端口。 */
public interface TenantBookGatePort {

    TenantSummary resolveEnabledTenant(String tenantCode);

    TenantBookContext resolveEnabledForUpdate(String tenantCode, String bookCode);
}
