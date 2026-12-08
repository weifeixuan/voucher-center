package com.example.voucher.module.system.domain;

import java.util.List;

/** 登录结果。 */
public record LoginResult(String accessToken, String userType, String realName,
                          boolean mustChangePassword, List<String> permissions, Long tenantId) {
}
