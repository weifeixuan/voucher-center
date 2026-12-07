package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;

import java.math.BigDecimal;
import java.util.List;

/** 默认的平衡校验实现。 */
public final class DefaultBalanceChecker implements BalanceChecker {

    @Override
    public BalanceResult check(List<BalanceLine> lines) {
        if (lines == null || lines.size() < 2) {
            return BalanceResult.fail(BalanceError.TOO_FEW_ENTRIES);
        }
        BigDecimal debit = BigDecimal.ZERO;
        BigDecimal credit = BigDecimal.ZERO;
        for (BalanceLine line : lines) {
            if (line == null || line.side() == null || line.amount() == null) {
                return BalanceResult.fail(BalanceError.INVALID_AMOUNT);
            }
            if (line.side() == EntrySide.DEBIT) {
                debit = debit.add(line.amount());
            } else if (line.side() == EntrySide.CREDIT) {
                credit = credit.add(line.amount());
            } else {
                return BalanceResult.fail(BalanceError.INVALID_AMOUNT);
            }
        }
        return debit.compareTo(credit) == 0
                ? BalanceResult.ok()
                : BalanceResult.fail(BalanceError.UNBALANCED);
    }
}
