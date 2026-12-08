package com.example.voucher.module.tenant.domain;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.UserRepository;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 平台管理员开通租户。 */
@Service
public class TenantProvisionUseCase {

    private final TenantMapper tenantMapper;
    private final BookMapper bookMapper;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    public TenantProvisionUseCase(TenantMapper tenantMapper, BookMapper bookMapper,
                                  RoleRepository roleRepository, UserRepository userRepository) {
        this.tenantMapper = tenantMapper;
        this.bookMapper = bookMapper;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Long provision(String tenantCode, String tenantName, String adminUsername,
                          String adminPasswordHash, String adminRealName) {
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
                    com.example.voucher.module.auth.domain.Permissions.SYSTEM_ROLE_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.BOOK_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.ACCOUNT_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.TEMPLATE_MANAGE,
                    com.example.voucher.module.auth.domain.Permissions.TEMPLATE_PUBLISH,
                    com.example.voucher.module.auth.domain.Permissions.PUSH_VIEW,
                    com.example.voucher.module.auth.domain.Permissions.PUSH_RETRY));
            return null;
        });
        TenantContext.runWithoutTenant(() -> userRepository.createUser(tenantId, adminUsername,
                adminPasswordHash, adminRealName, "TENANT", true, null, List.of(roleId)));
        return tenantId;
    }

    @Transactional
    public void updateStatus(Long tenantId, String status) {
        TenantContext.runWithoutTenant(() -> {
            tenantMapper.updateStatus(tenantId, status);
            return null;
        });
    }
}
