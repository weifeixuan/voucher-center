package com.example.voucher.module.tenant.service;

import com.example.voucher.module.tenant.infrastructure.entity.TenantRow;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantQueryApplicationServiceTest {

    @Test
    void listMapsPageRows() {
        TenantMapper tenantMapper = mock(TenantMapper.class);
        TenantQueryApplicationService service = new TenantQueryApplicationService(tenantMapper);
        TenantRow row = new TenantRow();
        row.setId(1L);
        row.setTenantCode("T001");
        row.setTenantName("测试租户");
        row.setStatus("ENABLED");
        row.setCreateTime(LocalDateTime.of(2026, 12, 10, 10, 0));
        when(tenantMapper.findPage("T001", null, null, 0, 20)).thenReturn(List.of(row));
        when(tenantMapper.countPage("T001", null, null)).thenReturn(1L);

        var result = service.list("T001", null, null, 1, 20);

        assertThat(result.total()).isEqualTo(1L);
        assertThat(result.items()).singleElement()
                .satisfies(item -> assertThat(item.tenantCode()).isEqualTo("T001"));
    }
}
