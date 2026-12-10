package com.example.voucher.module.tenant.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.PasswordHasher;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 平台管理员开通和启停租户。 */
@Service
public class TenantProvisionApplicationService {

    private final TenantMapper tenantMapper;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public TenantProvisionApplicationService(TenantMapper tenantMapper,
                                             RoleRepository roleRepository,
                                             UserRepository userRepository,
                                             PasswordHasher passwordHasher) {
        this.tenantMapper = tenantMapper;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional
    public Long provision(String tenantCode, String tenantName, String adminUsername,
                          String adminPassword, String adminRealName) {
        if (TenantContext.runWithoutTenant(() -> tenantMapper.findByCode(tenantCode)) != null) {
            throw new BizException(ErrorCode.TENANT_CODE_EXISTS, "租户编码已存在：" + tenantCode);
        }
        if (TenantContext.runWithoutTenant(() ->
                userRepository.findByUsername(adminUsername)).isPresent()) {
            throw new BizException(ErrorCode.USERNAME_EXISTS, "用户名已存在：" + adminUsername);
        }
        Map<String, Object> tenantRow = TenantContext.runWithoutTenant(() -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tenantCode", tenantCode);
            row.put("tenantName", tenantName);
            row.put("status", "ENABLED");
            row.put("createBy", null);
            tenantMapper.insert(row);
            return row;
        });
        Long tenantId = ((Number) tenantRow.get("id")).longValue();
        Long roleId = TenantContext.runWithoutTenant(() ->
                roleRepository.createRole(tenantId, "TENANT_ADMIN", "租户管理员",
                        "内置租户管理员", true, null));
        TenantContext.runWithoutTenant(() -> {
            roleRepository.replacePermissions(tenantId, roleId, List.of(
                    com.example.voucher.module.auth.domain.Permissions.SYSTEM_USER_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.SYSTEM_USER_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.SYSTEM_ROLE_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.SYSTEM_ROLE_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.EVENT_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.VOUCHER_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.BOOK_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.BOOK_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.ACCOUNT_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.ACCOUNT_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.ROUTE_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.TEMPLATE_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.TEMPLATE_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.TEMPLATE_PUBLISH,
                    com.example.voucher.module.auth.domain.Permissions.PUSH_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.PUSH_RETRY));
            return null;
        });
        TenantContext.runWithoutTenant(() -> userRepository.createUser(tenantId, adminUsername,
                passwordHasher.hash(adminPassword), adminRealName, "TENANT", true, null,
                List.of(roleId)));
        return tenantId;
    }

    @Transactional
    public void updateStatus(Long tenantId, String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
        TenantContext.runWithoutTenant(() -> {
            tenantMapper.updateStatus(tenantId, status);
            return null;
        });
    }
}
