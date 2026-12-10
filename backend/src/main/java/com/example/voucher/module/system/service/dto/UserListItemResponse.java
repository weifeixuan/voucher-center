package com.example.voucher.module.system.service.dto;

import java.util.List;

/** 用户列表项。 */
public record UserListItemResponse(
        Long id,
        String username,
        String realName,
        String status,
        boolean mustChangePassword,
        List<RoleRef> roles) {

    public record RoleRef(Long id, String roleCode, String roleName) {
    }
}
