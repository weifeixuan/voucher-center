package com.example.voucher.module.template.domain;

import java.util.Map;

/**
 * 模板匹配的输入快照。
 *
 * @param tenantId        租户
 * @param bookId          账套
 * @param bizModelCode    业务模型编码
 * @param eventTypeCode   事件类型编码
 * @param dimensionValues 维度编码到维度值编码的映射
 */
public record TemplateMatchInput(Long tenantId, Long bookId, String bizModelCode, String eventTypeCode,
                                 Map<String, DimensionValue> dimensionValues) {

    public TemplateMatchInput {
        dimensionValues = dimensionValues == null ? Map.of() : Map.copyOf(dimensionValues);
    }
}
