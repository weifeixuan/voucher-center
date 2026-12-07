package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.TemplateMatchInput;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 分录计算的输入。
 *
 * @param matchInput 事件快照
 * @param amounts    金额项编码到金额的映射
 */
public record EntryCalculationInput(TemplateMatchInput matchInput, Map<String, BigDecimal> amounts) {

    public EntryCalculationInput {
        amounts = amounts == null ? Map.of() : Map.copyOf(amounts);
    }
}
