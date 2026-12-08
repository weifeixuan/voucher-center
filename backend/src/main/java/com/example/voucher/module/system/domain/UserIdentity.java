package com.example.voucher.module.system.domain;

import java.time.LocalDateTime;
import java.util.List;

/** 用户档案与权限。 */
public record UserIdentity(Long tenantId, String username, String passwordHash, String realName,
                           String userType, String status, Long userId, int loginFailCount,
                           LocalDateTime lockEndTime, boolean mustChangePassword,
                           List<String> permissions) {

    public boolean enabled() {
        return "ENABLED".equals(status);
    }

    public boolean lockedNow() {
        return lockEndTime != null && lockEndTime.isAfter(LocalDateTime.now());
    }
}
