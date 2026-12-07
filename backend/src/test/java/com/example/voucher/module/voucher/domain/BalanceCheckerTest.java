package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceCheckerTest {

    private final BalanceChecker checker = new DefaultBalanceChecker();

    @Test
    void 借贷相等且分录不少于两条时通过() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.CREDIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void 多行分录合计相等时通过() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.DEBIT, "50.00"),
                line(EntrySide.CREDIT, "150.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void 借贷不等时返回不平衡() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.CREDIT, "90.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.UNBALANCED));
    }

    @Test
    void 分录少于两条时返回分录不足() {
        BalanceResult result = checker.check(List.of(line(EntrySide.DEBIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.TOO_FEW_ENTRIES));
    }

    @Test
    void 空分录返回分录不足() {
        BalanceResult result = checker.check(List.of());

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.TOO_FEW_ENTRIES));
    }

    @Test
    void 红字金额为负数时仍按借贷相等判断() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "-100.00"),
                line(EntrySide.CREDIT, "-100.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void 金额为空时返回非法金额() {
        BalanceResult result = checker.check(List.of(
                new BalanceLine(EntrySide.DEBIT, null),
                line(EntrySide.CREDIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.INVALID_AMOUNT));
    }

    private BalanceLine line(EntrySide side, String amount) {
        return new BalanceLine(side, new BigDecimal(amount));
    }
}
