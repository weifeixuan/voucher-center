package com.example.voucher.module.system.domain;

/** 角色摘要。 */
public record RoleSummary(Long id, Long tenantId, String roleCode, String roleName,
                          String remark, boolean builtIn) {
}
