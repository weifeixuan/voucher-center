package com.example.voucher.module.auth.domain;

import java.util.List;

/** 当前登录用户。 */
public record AuthenticatedUser(long userId, Long tenantId, String username, String realName,
                                String userType, List<String> permissions) {
}
