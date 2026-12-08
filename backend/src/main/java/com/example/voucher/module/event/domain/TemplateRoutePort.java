package com.example.voucher.module.event.domain;

/** 事件用例调用模板路由的端口。 */
public interface TemplateRoutePort {

    TemplateRouteResult route(TenantBookContext context, EventSnapshot snapshot);
}
