package com.example.voucher.module.system.infrastructure.mapper;

import com.example.voucher.module.system.infrastructure.entity.SysUserRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface SysUserMapper {

    SysUserRow findByUsername(@Param("username") String username);

    SysUserRow findById(@Param("userId") Long userId);

    List<SysUserRow> findByTenant(@Param("tenantId") Long tenantId);

    List<SysUserRow> findPage(@Param("tenantId") Long tenantId,
                              @Param("username") String username,
                              @Param("realName") String realName,
                              @Param("status") String status,
                              @Param("offset") int offset,
                              @Param("size") int size);

    long countPage(@Param("tenantId") Long tenantId,
                   @Param("username") String username,
                   @Param("realName") String realName,
                   @Param("status") String status);

    void insert(Map<String, Object> row);

    void updateStatus(@Param("tenantId") Long tenantId, @Param("userId") Long userId,
                      @Param("status") String status);

    void resetPassword(@Param("tenantId") Long tenantId, @Param("userId") Long userId,
                       @Param("passwordHash") String passwordHash);

    void changePassword(@Param("userId") Long userId, @Param("passwordHash") String passwordHash);

    void recordLoginSuccess(@Param("userId") Long userId);

    void recordLoginFailure(@Param("userId") Long userId, @Param("lockEndTime") LocalDateTime lockEndTime);

    void deleteRoles(@Param("userId") Long userId);

    void insertRoles(@Param("tenantId") Long tenantId, @Param("userId") Long userId,
                     @Param("roleIds") List<Long> roleIds);
}
