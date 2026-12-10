package com.example.voucher.module.system.domain;

/** 登录时检查租户是否仍可用。 */
public interface TenantStatusPort {

    boolean isEnabled(Long tenantId);
}
