package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateDefinition;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 默认的分录计算实现。 */
public final class DefaultEntryCalculator implements EntryCalculator {

    @Override
    public CalculationResult calculate(EntryCalculationInput input, TemplateDefinition template,
                                       SubjectResolver subjectResolver) {
        List<RuleDefinition> rules = template.rules().stream()
                .sorted(Comparator.comparingInt(RuleDefinition::lineNo))
                .toList();
        List<CalculatedEntry> entries = new ArrayList<>();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (RuleDefinition rule : rules) {
            if (rule.side() == null) {
                return CalculationResult.failure(CalculationError.INVALID_AMOUNT);
            }
            if (rule.subjectSourceType() != SubjectSourceType.FIXED
                    || rule.amountSourceType() != AmountSourceType.ITEM) {
                return CalculationResult.failure(CalculationError.UNSUPPORTED_SOURCE);
            }
            BigDecimal amount = input.amounts().get(rule.amountItemCode());
            if (amount == null) {
                return CalculationResult.failure(CalculationError.AMOUNT_ITEM_MISSING);
            }
            if (rule.skipIfZero() && amount.signum() == 0) {
                continue;
            }
            AccountReference account = subjectResolver.resolveFixed(rule.accountCode()).orElse(null);
            if (account == null) {
                return CalculationResult.failure(CalculationError.ACCOUNT_NOT_FOUND);
            }
            entries.add(new CalculatedEntry(rule.lineNo(), rule.side(), account.code(), account.name(),
                    amount, rule.ruleCode(), rule.summary(), List.of()));
            if (rule.side() == EntrySide.DEBIT) {
                totalDebit = totalDebit.add(amount);
            } else {
                totalCredit = totalCredit.add(amount);
            }
        }
        return CalculationResult.success(entries, totalDebit, totalCredit);
    }
}
