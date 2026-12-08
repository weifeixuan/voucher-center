package com.example.voucher.module.event.infrastructure;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.event.domain.TenantBookContext;
import com.example.voucher.module.event.domain.TenantBookGatePort;
import com.example.voucher.module.event.domain.TenantSummary;
import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.tenant.infrastructure.entity.TenantRow;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import org.springframework.stereotype.Component;

/** 基于租户和账套数据的事件门禁适配器。 */
@Component
public class TenantBookGateAdapter implements TenantBookGatePort {

    private static final String ENABLED = "ENABLED";

    private final TenantMapper tenantMapper;
    private final BookMapper bookMapper;

    public TenantBookGateAdapter(TenantMapper tenantMapper, BookMapper bookMapper) {
        this.tenantMapper = tenantMapper;
        this.bookMapper = bookMapper;
    }

    @Override
    public TenantSummary resolveEnabledTenant(String tenantCode) {
        TenantRow tenant = TenantContext.runWithoutTenant(() -> tenantMapper.findByCode(tenantCode));
        if (tenant == null || !ENABLED.equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.TENANT_NOT_FOUND, "租户不存在或已停用：" + tenantCode);
        }
        TenantContext.set(tenant.getId(), null);
        return new TenantSummary(tenant.getId());
    }

    @Override
    public TenantBookContext resolveEnabledForUpdate(String tenantCode, String bookCode) {
        TenantSummary tenant = resolveEnabledTenant(tenantCode);
        try {
            tenantMapper.findByIdForUpdate(tenant.tenantId());
            AcctBookRow book = bookMapper.findBook(tenant.tenantId(), bookCode);
            if (book == null || !ENABLED.equals(book.getStatus())) {
                throw new BizException(ErrorCode.BOOK_NOT_FOUND,
                        "账套不存在或已停用：" + bookCode);
            }
            return new TenantBookContext(tenant.tenantId(), book.getId());
        } finally {
            TenantContext.set(tenant.tenantId(), null);
        }
    }
}
