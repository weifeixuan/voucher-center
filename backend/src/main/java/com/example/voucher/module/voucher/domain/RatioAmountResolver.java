package com.example.voucher.module.voucher.domain;

import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 金额项乘以比例，结果四舍五入到两位小数。 */
public final class RatioAmountResolver implements AmountResolver {

    @Override
    public AmountSourceType type() {
        return AmountSourceType.RATIO;
    }

    @Override
    public AmountResolution resolve(RuleDefinition rule, AmountContext context) {
        BigDecimal item = context.input().amounts().get(rule.amountItemCode());
        if (item == null) {
            return AmountResolution.fail(CalculationError.AMOUNT_ITEM_MISSING);
        }
        if (rule.ratio() == null) {
            return AmountResolution.fail(CalculationError.INVALID_AMOUNT);
        }
        return AmountResolution.ok(item.multiply(rule.ratio()).setScale(2, RoundingMode.HALF_UP));
    }
}
