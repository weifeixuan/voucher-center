package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.TemplateMatchInput;

import java.math.BigDecimal;
import java.util.List;

/**
 * 分录计算的输入。
 *
 * @param matchInput 事件快照
 * @param amounts    金额项列表
 */
public record EntryCalculationInput(TemplateMatchInput matchInput, List<AmountItem> amounts) {

    public EntryCalculationInput {
        amounts = amounts == null ? List.of() : List.copyOf(amounts);
    }

    /** 按金额项编码取金额；不存在时返回 null。 */
    public BigDecimal amountOf(String itemCode) {
        return amounts.stream()
                .filter(item -> item.code().equals(itemCode))
                .map(AmountItem::amount)
                .findFirst()
                .orElse(null);
    }
}
