package com.example.voucher.module.system.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.auth.domain.Permissions;
import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.infrastructure.entity.SysRoleRow;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import com.example.voucher.module.system.service.dto.RoleCreatedResponse;
import com.example.voucher.module.system.service.dto.RoleListItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 角色管理应用服务。 */
@Service
public class RoleApplicationService {

    private final SysRoleMapper roleMapper;
    private final RoleRepository roleRepository;

    public RoleApplicationService(SysRoleMapper roleMapper, RoleRepository roleRepository) {
        this.roleMapper = roleMapper;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<RoleListItemResponse> list(String roleCode, String roleName,
                                                 Integer page, Integer size) {
        Long tenantId = requireTenant();
        PageParams params = PageParams.of(page, size);
        List<SysRoleRow> rows = roleMapper.findPage(tenantId, roleCode, roleName,
                params.offset(), params.size());
        long total = roleMapper.countPage(tenantId, roleCode, roleName);
        return new PageResult<>(rows.stream().map(row -> new RoleListItemResponse(row.getId(),
                row.getRoleCode(), row.getRoleName(), Boolean.TRUE.equals(row.getBuiltIn()),
                roleRepository.permissions(tenantId, row.getId()))).toList(), total,
                params.page(), params.size());
    }

    @Transactional
    public RoleCreatedResponse create(String roleCode, String roleName, String remark) {
        Long tenantId = requireTenant();
        if (roleMapper.findByCode(tenantId, roleCode) != null) {
            throw new BizException(ErrorCode.ROLE_CODE_EXISTS, "角色编码已存在：" + roleCode);
        }
        Long roleId = roleRepository.createRole(tenantId, roleCode, roleName, remark, false,
                TenantContext.getUserId());
        return new RoleCreatedResponse(roleId);
    }

    @Transactional
    public void replacePermissions(Long roleId, List<String> permissions) {
        Long tenantId = requireTenant();
        validatePermissions(permissions);
        var role = roleRepository.findById(tenantId, roleId)
                .filter(item -> tenantId.equals(item.tenantId()))
                .orElseThrow(() -> new BizException(ErrorCode.ROLE_NOT_FOUND,
                        "角色不存在：" + roleId));
        if (role.builtIn()) {
            throw new BizException(ErrorCode.INVALID_STATE, "内置角色不允许修改权限");
        }
        roleRepository.replacePermissions(tenantId, roleId, permissions);
    }

    private void validatePermissions(List<String> permissions) {
        for (String permission : permissions) {
            if (!Permissions.isTenantAssignable(permission)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "不允许分配权限：" + permission);
            }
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
