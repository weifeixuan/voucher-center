package com.example.voucher.module.system.infrastructure.mapper;

import com.example.voucher.module.system.infrastructure.entity.SysRoleRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysRoleMapper {

    List<SysRoleRow> findByTenant(@Param("tenantId") Long tenantId);

    SysRoleRow findById(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    void insert(Map<String, Object> row);

    List<String> findPermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    List<String> findPermissionsByUser(@Param("tenantId") Long tenantId,
                                       @Param("userId") Long userId);

    void deletePermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId);

    void insertPermissions(@Param("tenantId") Long tenantId, @Param("roleId") Long roleId,
                           @Param("permissions") List<String> permissions);
}
