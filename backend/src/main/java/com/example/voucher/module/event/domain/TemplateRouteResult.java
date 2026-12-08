package com.example.voucher.module.event.domain;

import com.example.voucher.module.template.domain.TemplateDefinition;

/** 模板路由结果，保留事件状态更新所需的完整语义。 */
public record TemplateRouteResult(
        TemplateRouteStatus status,
        Long templateId,
        TemplateDefinition template,
        String reason) {

    public static TemplateRouteResult matched(Long templateId, TemplateDefinition template) {
        return new TemplateRouteResult(TemplateRouteStatus.MATCHED, templateId, template, null);
    }

    public static TemplateRouteResult notMatched() {
        return new TemplateRouteResult(TemplateRouteStatus.NOT_MATCHED, null, null, "没有匹配到模板");
    }

    public static TemplateRouteResult conflict(String reason) {
        return new TemplateRouteResult(TemplateRouteStatus.CONFLICT, null, null, reason);
    }
}
