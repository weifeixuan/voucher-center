package com.example.voucher.module.tenant.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.tenant.infrastructure.entity.TenantRow;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import com.example.voucher.module.tenant.service.dto.TenantListItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 租户只读查询。 */
@Service
public class TenantQueryApplicationService {

    private final TenantMapper tenantMapper;

    public TenantQueryApplicationService(TenantMapper tenantMapper) {
        this.tenantMapper = tenantMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<TenantListItemResponse> list(String tenantCode, String tenantName,
                                                   String status, Integer page, Integer size) {
        PageParams params = PageParams.of(page, size);
        List<TenantRow> rows = tenantMapper.findPage(tenantCode, tenantName, status,
                params.offset(), params.size());
        long total = tenantMapper.countPage(tenantCode, tenantName, status);
        return new PageResult<>(rows.stream().map(this::toResponse).toList(), total,
                params.page(), params.size());
    }

    private TenantListItemResponse toResponse(TenantRow row) {
        return new TenantListItemResponse(row.getId(), row.getTenantCode(), row.getTenantName(),
                row.getStatus(), row.getCreateTime());
    }
}
