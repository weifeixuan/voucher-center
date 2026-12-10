package com.example.voucher.module.system.infrastructure.mapper;

import com.example.voucher.module.system.infrastructure.entity.SysRoleRow;
import com.example.voucher.module.system.infrastructure.entity.UserRoleRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysRoleMapper {

    List<SysRoleRow> findByTenant(@Param("tenantId") Long tenantId);

    List<SysRoleRow> findPage(@Param("tenantId") Long tenantId,
                              @Param("roleCode") String roleCode,
                              @Param("roleName") String roleName,
                              @Param("offset") int offset,
                              @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId,
                   @Param("roleCode") String roleCode,
                   @Param("roleName") String roleName);

    SysRoleRow findById(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    SysRoleRow findByCode(@Param("tenantId") Long tenantId, @Param("roleCode") String roleCode);

    void insert(Map<String, Object> row);

    List<String> findPermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    List<String> findPermissionsByUser(@Param("tenantId") Long tenantId,
                                       @Param("userId") Long userId);

    void deletePermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    void insertPermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId,
                           @Param("permissions") List<String> permissions);

    List<UserRoleRow> findUserRolesByUserIds(@Param("tenantId") Long tenantId,
                                             @Param("userIds") List<Long> userIds);
}
