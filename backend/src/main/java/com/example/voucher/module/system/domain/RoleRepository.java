package com.example.voucher.module.system.domain;

import java.util.List;
import java.util.Optional;

/** 角色与权限持久化端口。 */
public interface RoleRepository {

    List<RoleSummary> findByTenant(Long tenantId);

    Optional<RoleSummary> findById(Long tenantId, Long roleId);

    Long createRole(Long tenantId, String roleCode, String roleName, String remark,
                    boolean builtIn, Long createBy);

    List<String> permissions(Long tenantId, Long roleId);

    List<String> permissionsByUser(Long tenantId, Long userId);

    void replacePermissions(Long tenantId, Long roleId, List<String> permissions);
}
