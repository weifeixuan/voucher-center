package com.example.voucher.module.system.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.system.infrastructure.entity.SysUserRow;
import com.example.voucher.module.system.infrastructure.entity.UserRoleRow;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import com.example.voucher.module.system.infrastructure.mapper.SysUserMapper;
import com.example.voucher.module.system.service.dto.UserCreatedResponse;
import com.example.voucher.module.system.service.dto.UserListItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 用户管理应用服务。 */
@Service
public class UserApplicationService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordHasher passwordHasher;

    public UserApplicationService(SysUserMapper userMapper, SysRoleMapper roleMapper,
                                  UserRepository userRepository, RoleRepository roleRepository,
                                  PasswordHasher passwordHasher) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional(readOnly = true)
    public PageResult<UserListItemResponse> list(String username, String realName, String status,
                                                 Integer page, Integer size) {
        Long tenantId = requireTenant();
        PageParams params = PageParams.of(page, size);
        List<SysUserRow> rows = userMapper.findPage(tenantId, username, realName, status,
                params.offset(), params.size());
        long total = userMapper.countPage(tenantId, username, realName, status);
        Map<Long, List<UserListItemResponse.RoleRef>> roles = loadRoles(tenantId, rows);
        return new PageResult<>(rows.stream().map(row -> new UserListItemResponse(row.getId(),
                row.getUsername(), row.getRealName(), row.getStatus(),
                Boolean.TRUE.equals(row.getMustChangePwd()),
                roles.getOrDefault(row.getId(), List.of()))).toList(), total, params.page(),
                params.size());
    }

    @Transactional
    public UserCreatedResponse create(String username, String realName, String password,
                                      List<Long> roleIds) {
        Long tenantId = requireTenant();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new BizException(ErrorCode.USERNAME_EXISTS, "用户名已存在：" + username);
        }
        validateRoles(tenantId, roleIds);
        Long userId = userRepository.createUser(tenantId, username,
                passwordHasher.hash(password), realName, "TENANT", true,
                TenantContext.getUserId(), roleIds);
        return new UserCreatedResponse(userId);
    }

    @Transactional
    public void updateStatus(Long userId, String status) {
        Long tenantId = requireTenant();
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
        userRepository.updateStatus(tenantId, userId, status);
    }

    @Transactional
    public void resetPassword(Long userId, String password) {
        Long tenantId = requireTenant();
        userRepository.resetPassword(tenantId, userId, passwordHasher.hash(password),
                TenantContext.getUserId());
    }

    @Transactional
    public void replaceRoles(Long userId, List<Long> roleIds) {
        Long tenantId = requireTenant();
        validateRoles(tenantId, roleIds);
        var user = userRepository.findById(userId)
                .filter(item -> tenantId.equals(item.tenantId()))
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "用户不存在：" + userId));
        userRepository.replaceRoles(tenantId, user.userId(), roleIds);
    }

    private Map<Long, List<UserListItemResponse.RoleRef>> loadRoles(Long tenantId,
                                                                    List<SysUserRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        List<Long> userIds = rows.stream().map(SysUserRow::getId).toList();
        return roleMapper.findUserRolesByUserIds(tenantId, userIds).stream()
                .collect(Collectors.groupingBy(UserRoleRow::getUserId,
                        Collectors.mapping(row -> new UserListItemResponse.RoleRef(
                                row.getRoleId(), row.getRoleCode(), row.getRoleName()),
                                Collectors.toList())));
    }

    private void validateRoles(Long tenantId, List<Long> roleIds) {
        for (Long roleId : roleIds) {
            roleRepository.findById(tenantId, roleId)
                    .filter(role -> tenantId.equals(role.tenantId()))
                    .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND,
                            "角色不存在：" + roleId));
        }
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }
}
