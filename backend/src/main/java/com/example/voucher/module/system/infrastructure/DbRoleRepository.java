package com.example.voucher.module.system.infrastructure;

import com.example.voucher.module.system.domain.RoleRepository;
import com.example.voucher.module.system.domain.RoleSummary;
import com.example.voucher.module.system.infrastructure.entity.SysRoleRow;
import com.example.voucher.module.system.infrastructure.mapper.SysRoleMapper;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 角色的数据库适配器。 */
@Component
public class DbRoleRepository implements RoleRepository {

    private final SysRoleMapper roleMapper;

    public DbRoleRepository(SysRoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    @Override
    public List<RoleSummary> findByTenant(Long tenantId) {
        return roleMapper.findByTenant(tenantId).stream().map(this::toSummary).toList();
    }

    @Override
    public Optional<RoleSummary> findById(Long tenantId, Long roleId) {
        return Optional.ofNullable(roleMapper.findById(tenantId, roleId)).map(this::toSummary);
    }

    @Override
    public Long createRole(Long tenantId, String roleCode, String roleName, String remark,
                           boolean builtIn, Long createBy) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("roleCode", roleCode);
        row.put("roleName", roleName);
        row.put("remark", remark);
        row.put("builtIn", builtIn);
        row.put("createBy", createBy);
        roleMapper.insert(row);
        return ((Number) row.get("id")).longValue();
    }

    @Override
    public List<String> permissions(Long tenantId, Long roleId) {
        return roleMapper.findPermissions(tenantId, roleId);
    }

    @Override
    public List<String> permissionsByUser(Long tenantId, Long userId) {
        return roleMapper.findPermissionsByUser(tenantId, userId);
    }

    @Override
    public void replacePermissions(Long tenantId, Long roleId, List<String> permissions) {
        roleMapper.deletePermissions(tenantId, roleId);
        if (permissions != null && !permissions.isEmpty()) {
            roleMapper.insertPermissions(tenantId, roleId, permissions);
        }
    }

    private RoleSummary toSummary(SysRoleRow row) {
        return new RoleSummary(row.getId(), row.getTenantId(), row.getRoleCode(),
                row.getRoleName(), row.getRemark(), Boolean.TRUE.equals(row.getBuiltIn()));
    }
}
