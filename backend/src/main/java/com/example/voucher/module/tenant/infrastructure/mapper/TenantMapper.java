package com.example.voucher.module.tenant.infrastructure.mapper;

import com.example.voucher.module.tenant.infrastructure.entity.TenantEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TenantMapper {

    TenantEntity findByCode(@Param("tenantCode") String tenantCode);

    TenantEntity findByIdForUpdate(@Param("id") Long id);
}
