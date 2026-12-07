package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceCheckerTest {

    private final BalanceChecker checker = new DefaultBalanceChecker();

    @Test
    void balancedEntriesPass() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.CREDIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void multipleEntriesWithEqualTotalsPass() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.DEBIT, "50.00"),
                line(EntrySide.CREDIT, "150.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void unbalancedEntriesReturnUnbalanced() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "100.00"),
                line(EntrySide.CREDIT, "90.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.UNBALANCED));
    }

    @Test
    void fewerThanTwoEntriesReturnTooFew() {
        BalanceResult result = checker.check(List.of(line(EntrySide.DEBIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.TOO_FEW_ENTRIES));
    }

    @Test
    void emptyEntriesReturnTooFew() {
        BalanceResult result = checker.check(List.of());

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.TOO_FEW_ENTRIES));
    }

    @Test
    void negativeRedEntriesStillBalance() {
        BalanceResult result = checker.check(List.of(
                line(EntrySide.DEBIT, "-100.00"),
                line(EntrySide.CREDIT, "-100.00")));

        assertThat(result).isEqualTo(BalanceResult.ok());
    }

    @Test
    void nullAmountReturnsInvalidAmount() {
        BalanceResult result = checker.check(List.of(
                new BalanceLine(EntrySide.DEBIT, null),
                line(EntrySide.CREDIT, "100.00")));

        assertThat(result).isEqualTo(BalanceResult.fail(BalanceError.INVALID_AMOUNT));
    }

    private BalanceLine line(EntrySide side, String amount) {
        return new BalanceLine(side, new BigDecimal(amount));
    }
}
