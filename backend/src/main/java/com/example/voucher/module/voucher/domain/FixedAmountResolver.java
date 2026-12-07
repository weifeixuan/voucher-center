package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;

/** 固定金额。 */
public final class FixedAmountResolver implements AmountResolver {

    @Override
    public AmountSourceType type() {
        return AmountSourceType.FIXED;
    }

    @Override
    public AmountResolution resolve(RuleDefinition rule, AmountContext context) {
        return rule.fixedAmount() == null
                ? AmountResolution.fail(CalculationError.INVALID_AMOUNT)
                : AmountResolution.ok(rule.fixedAmount());
    }
}
