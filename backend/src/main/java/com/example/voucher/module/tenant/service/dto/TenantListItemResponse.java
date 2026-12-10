package com.example.voucher.module.tenant.service.dto;

import java.time.LocalDateTime;

/** 租户列表项。 */
public record TenantListItemResponse(
        Long id,
        String tenantCode,
        String tenantName,
        String status,
        LocalDateTime createTime) {
}
