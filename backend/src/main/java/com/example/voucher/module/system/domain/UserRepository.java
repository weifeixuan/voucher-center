package com.example.voucher.module.system.domain;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

/** 用户与角色持久化端口。 */
public interface UserRepository {

    Optional<UserIdentity> findByUsername(String username);

    Optional<UserIdentity> findById(Long userId);

    List<UserIdentity> findByTenant(Long tenantId);

    Long createUser(Long tenantId, String username, String passwordHash, String realName,
                    String userType, boolean mustChangePassword, Long createBy,
                    List<Long> roleIds);

    void updateStatus(Long tenantId, Long userId, String status);

    void resetPassword(Long tenantId, Long userId, String passwordHash, Long updateBy);

    void changePassword(Long tenantId, Long userId, String passwordHash);

    void recordLoginSuccess(Long tenantId, Long userId);

    void recordLoginFailure(Long tenantId, Long userId, LocalDateTime lockEndTime);

    void replaceRoles(Long tenantId, Long userId, List<Long> roleIds);
}
