package com.example.voucher.module.tenant.infrastructure.mapper;

import com.example.voucher.module.tenant.infrastructure.entity.TenantRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface TenantMapper {

    TenantRow findByCode(@Param("tenantCode") String tenantCode);

    TenantRow findByIdForUpdate(@Param("id") Long id);

    java.util.List<TenantRow> findAll();

    void insert(Map<String, Object> row);

    void updateStatus(@Param("tenantId") Long tenantId, @Param("status") String status);
}
