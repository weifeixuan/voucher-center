package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateDefinition;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 默认的分录计算实现。 */
public final class DefaultEntryCalculator implements EntryCalculator {

    private static final Map<AmountSourceType, AmountResolver> AMOUNT_RESOLVERS = Map.of(
            AmountSourceType.ITEM, new ItemAmountResolver(),
            AmountSourceType.RATIO, new RatioAmountResolver(),
            AmountSourceType.FIXED, new FixedAmountResolver(),
            AmountSourceType.BALANCE, new BalanceAmountResolver());

    @Override
    public CalculationResult calculate(EntryCalculationInput input, TemplateDefinition template,
                                       SubjectResolver subjectResolver) {
        List<RuleDefinition> rules = template.rules().stream()
                .sorted(Comparator.comparingInt(RuleDefinition::lineNo))
                .toList();
        List<RuleDefinition> balanceRules = rules.stream()
                .filter(rule -> rule.amountSourceType() == AmountSourceType.BALANCE)
                .toList();
        if (balanceRules.size() > 1) {
            return CalculationResult.failure(CalculationError.MULTIPLE_BALANCE_RULES);
        }
        List<CalculatedEntry> entries = new ArrayList<>();
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (RuleDefinition rule : rules) {
            if (rule.side() == null) {
                return CalculationResult.failure(CalculationError.INVALID_AMOUNT);
            }
            if (rule.amountSourceType() == AmountSourceType.BALANCE) {
                continue;
            }
            AmountResolution amountResolution = AMOUNT_RESOLVERS.get(rule.amountSourceType())
                    .resolve(rule, new AmountContext(input, totalDebit, totalCredit));
            if (amountResolution.error() != null) {
                return CalculationResult.failure(amountResolution.error());
            }
            BigDecimal amount = amountResolution.amount();
            if (rule.skipIfZero() && amount.signum() == 0) {
                continue;
            }
            AccountResolution accountResolution = resolveAccount(rule, input, subjectResolver);
            if (accountResolution.error() != null) {
                return CalculationResult.failure(accountResolution.error());
            }
            AccountReference account = accountResolution.account();
            entries.add(new CalculatedEntry(rule.lineNo(), rule.side(), account.code(), account.name(),
                    amount, rule.ruleCode(), rule.summary(), resolveAssists(rule, input)));
            if (rule.side() == EntrySide.DEBIT) {
                totalDebit = totalDebit.add(amount);
            } else {
                totalCredit = totalCredit.add(amount);
            }
        }
        if (!balanceRules.isEmpty()) {
            RuleDefinition balanceRule = balanceRules.get(0);
            AmountResolution amountResolution = AMOUNT_RESOLVERS.get(AmountSourceType.BALANCE)
                    .resolve(balanceRule, new AmountContext(input, totalDebit, totalCredit));
            BigDecimal amount = amountResolution.amount();
            if (!(balanceRule.skipIfZero() && amount.signum() == 0)) {
                AccountResolution accountResolution = resolveAccount(balanceRule, input, subjectResolver);
                if (accountResolution.error() != null) {
                    return CalculationResult.failure(accountResolution.error());
                }
                AccountReference account = accountResolution.account();
                entries.add(new CalculatedEntry(balanceRule.lineNo(), balanceRule.side(), account.code(),
                        account.name(), amount, balanceRule.ruleCode(), balanceRule.summary(),
                        resolveAssists(balanceRule, input)));
                if (balanceRule.side() == EntrySide.DEBIT) {
                    totalDebit = totalDebit.add(amount);
                } else {
                    totalCredit = totalCredit.add(amount);
                }
            }
        }
        entries.sort(Comparator.comparingInt(CalculatedEntry::lineNo));
        return CalculationResult.success(entries, totalDebit, totalCredit);
    }

    private List<Assist> resolveAssists(RuleDefinition rule, EntryCalculationInput input) {
        return rule.assistMapping().entrySet().stream()
                .map(entry -> {
                    DimensionValue dimension =
                            input.matchInput().dimensionValues().get(entry.getValue());
                    return dimension == null
                            ? null
                            : new Assist(entry.getKey(), dimension.code(), dimension.name());
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private AccountResolution resolveAccount(RuleDefinition rule, EntryCalculationInput input,
                                             SubjectResolver subjectResolver) {
        return switch (rule.subjectSourceType()) {
            case FIXED -> {
                AccountReference account = subjectResolver.resolveFixed(rule.accountCode()).orElse(null);
                yield account == null
                        ? AccountResolution.fail(CalculationError.ACCOUNT_NOT_FOUND)
                        : AccountResolution.ok(account);
            }
            case ROUTE -> {
                DimensionValue dimensionValue =
                        input.matchInput().dimensionValues().get(rule.routeDimensionCode());
                if (dimensionValue == null) {
                    yield AccountResolution.fail(CalculationError.ROUTE_NOT_FOUND);
                }
                AccountReference account = subjectResolver
                        .resolveRoute(rule.routeDimensionCode(), dimensionValue.code())
                        .orElse(null);
                yield account == null
                        ? AccountResolution.fail(CalculationError.ROUTE_NOT_FOUND)
                        : AccountResolution.ok(account);
            }
        };
    }

    private record AccountResolution(AccountReference account, CalculationError error) {

        static AccountResolution ok(AccountReference account) {
            return new AccountResolution(account, null);
        }

        static AccountResolution fail(CalculationError error) {
            return new AccountResolution(null, error);
        }
    }
}
