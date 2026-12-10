package com.example.voucher.module.system.infrastructure;

import com.example.voucher.module.system.domain.TenantStatusPort;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.springframework.stereotype.Component;

/** 用租户表实现登录租户状态检查。 */
@Component
public class TenantStatusAdapter implements TenantStatusPort {

    private final TenantMapper tenantMapper;

    public TenantStatusAdapter(TenantMapper tenantMapper) {
        this.tenantMapper = tenantMapper;
    }

    @Override
    public boolean isEnabled(Long tenantId) {
        if (tenantId == null) {
            return true;
        }
        var tenant = tenantMapper.findById(tenantId);
        return tenant != null && "ENABLED".equals(tenant.getStatus());
    }
}
