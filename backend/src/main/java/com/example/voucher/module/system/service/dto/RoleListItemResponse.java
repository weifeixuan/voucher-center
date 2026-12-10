package com.example.voucher.module.system.service.dto;

import java.util.List;

/** 角色列表项。 */
public record RoleListItemResponse(
        Long id,
        String roleCode,
        String roleName,
        boolean builtIn,
        List<String> permissions) {
}
