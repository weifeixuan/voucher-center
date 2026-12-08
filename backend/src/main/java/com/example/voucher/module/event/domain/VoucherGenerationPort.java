package com.example.voucher.module.event.domain;

/** 事件用例生成并保存凭证的端口。 */
public interface VoucherGenerationPort {

    VoucherGenerationResult generate(long eventId, TenantBookContext context, EventSnapshot snapshot,
                                     TemplateRouteResult route);
}
