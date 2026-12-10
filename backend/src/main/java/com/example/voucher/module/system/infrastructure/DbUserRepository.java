package com.example.voucher.module.system.infrastructure;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.system.domain.UserIdentity;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.system.infrastructure.entity.SysUserRow;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import com.example.voucher.module.system.infrastructure.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 用户与角色的数据库适配器。 */
@Component
public class DbUserRepository implements UserRepository {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    public DbUserRepository(SysUserMapper userMapper, SysRoleMapper roleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public Optional<UserIdentity> findByUsername(String username) {
        return TenantContext.runWithoutTenant(() -> Optional.ofNullable(
                userMapper.findByUsername(username)).map(this::toIdentity));
    }

    @Override
    public Optional<UserIdentity> findById(Long userId) {
        return TenantContext.runWithoutTenant(() -> Optional.ofNullable(
                userMapper.findById(userId)).map(this::toIdentity));
    }

    @Override
    public List<UserIdentity> findByTenant(Long tenantId) {
        return userMapper.findByTenant(tenantId).stream().map(this::toIdentity).toList();
    }

    @Override
    public Long createUser(Long tenantId, String username, String passwordHash, String realName,
                           String userType, boolean mustChangePassword, Long createBy,
                           List<Long> roleIds) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("username", username);
        row.put("passwordHash", passwordHash);
        row.put("realName", realName);
        row.put("userType", userType);
        row.put("status", "ENABLED");
        row.put("mustChangePwd", mustChangePassword);
        row.put("createBy", createBy);
        userMapper.insert(row);
        Long userId = ((Number) row.get("id")).longValue();
        if (roleIds != null && !roleIds.isEmpty()) {
            replaceRoles(tenantId, userId, roleIds);
        }
        return userId;
    }

    @Override
    public void updateStatus(Long tenantId, Long userId, String status) {
        userMapper.updateStatus(tenantId, userId, status);
    }

    @Override
    public void resetPassword(Long tenantId, Long userId, String passwordHash, Long updateBy) {
        userMapper.resetPassword(tenantId, userId, passwordHash);
    }

    @Override
    public void changePassword(Long tenantId, Long userId, String passwordHash) {
        userMapper.changePassword(userId, passwordHash);
    }

    @Override
    public void recordLoginSuccess(Long tenantId, Long userId) {
        TenantContext.runWithoutTenant(() -> {
            userMapper.recordLoginSuccess(userId);
            return null;
        });
    }

    @Override
    public void recordLoginFailure(Long tenantId, Long userId, LocalDateTime lockEndTime) {
        TenantContext.runWithoutTenant(() -> {
            userMapper.recordLoginFailure(userId, lockEndTime);
            return null;
        });
    }

    @Override
    public void replaceRoles(Long tenantId, Long userId, List<Long> roleIds) {
        userMapper.deleteRoles(userId);
        if (roleIds != null && !roleIds.isEmpty()) {
            userMapper.insertRoles(tenantId, userId, roleIds);
        }
    }

    private UserIdentity toIdentity(SysUserRow row) {
        return new UserIdentity(row.getTenantId(), row.getUsername(), row.getPasswordHash(),
                row.getRealName(), row.getUserType(), row.getStatus(),
                row.getId(),
                row.getLoginFailCount() == null ? 0 : row.getLoginFailCount().intValue(),
                row.getLockEndTime(), Boolean.TRUE.equals(row.getMustChangePwd()),
                roleMapper.findPermissionsByUser(row.getTenantId(), row.getId()));
    }
}
