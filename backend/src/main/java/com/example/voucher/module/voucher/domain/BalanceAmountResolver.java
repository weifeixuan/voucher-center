package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 平衡项：用借贷差额倒挤，结果四舍五入到两位小数。 */
public final class BalanceAmountResolver implements AmountResolver {

    @Override
    public AmountSourceType type() {
        return AmountSourceType.BALANCE;
    }

    @Override
    public AmountResolution resolve(RuleDefinition rule, AmountContext context) {
        BigDecimal amount = rule.side() == EntrySide.CREDIT
                ? context.totalDebit().subtract(context.totalCredit())
                : context.totalCredit().subtract(context.totalDebit());
        return AmountResolution.ok(amount.setScale(2, RoundingMode.HALF_UP));
    }
}
