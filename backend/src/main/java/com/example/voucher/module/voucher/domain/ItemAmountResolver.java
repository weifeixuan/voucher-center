package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;

import java.math.BigDecimal;

/** 直取金额项。 */
public final class ItemAmountResolver implements AmountResolver {

    @Override
    public AmountSourceType type() {
        return AmountSourceType.ITEM;
    }

    @Override
    public AmountResolution resolve(RuleDefinition rule, AmountContext context) {
        BigDecimal amount = context.input().amounts().get(rule.amountItemCode());
        return amount == null
                ? AmountResolution.fail(CalculationError.AMOUNT_ITEM_MISSING)
                : AmountResolution.ok(amount);
    }
}
