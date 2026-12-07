package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class EntryCalculatorTest {

    private final EntryCalculator calculator = new DefaultEntryCalculator();
    private final SubjectResolver subjectResolver = new MapSubjectResolver();

    @Test
    void fixedSubjectItemAmountGeneratesEntriesAndTotals() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void rulesSortedByLineNumber() {
        TemplateDefinition template = template(
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"),
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void missingAmountItemReturnsError() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of(), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.AMOUNT_ITEM_MISSING));
    }

    @Test
    void missingFixedAccountReturnsError() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "9999", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.ACCOUNT_NOT_FOUND));
    }

    @Test
    void zeroAmountSkippedWhenRuleSaysSkip() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.DEBIT, "1001", "FEE"),
                fixedItem("R3", 3, EntrySide.CREDIT, "2001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of(
                "PRINCIPAL", new BigDecimal("100.00"),
                "FEE", new BigDecimal("0.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(3, EntrySide.CREDIT, "2001", "贷款", "100.00", "R3")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void zeroAmountKeptWhenRuleDoesNotSkip() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.DEBIT, "1001", "FEE", false),
                fixedItem("R3", 3, EntrySide.CREDIT, "2001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of(
                "PRINCIPAL", new BigDecimal("100.00"),
                "FEE", new BigDecimal("0.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.DEBIT, "1001", "银行存款", "0.00", "R2"),
                entry(3, EntrySide.CREDIT, "2001", "贷款", "100.00", "R3")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void itemAmountUsedWithoutRounding() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.005")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.005", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.005", "R2")),
                new BigDecimal("100.005"), new BigDecimal("100.005")));
    }

    @Test
    void nullSideReturnsError() {
        RuleDefinition rule = new RuleDefinition("R1", 1, null, SubjectSourceType.FIXED, "1001", null,
                AmountSourceType.ITEM, "PRINCIPAL", null, null, true, null, Map.of());
        TemplateDefinition template = template(rule);
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.INVALID_AMOUNT));
    }

    @Test
    void routedSubjectUsesDimensionValue() {
        TemplateDefinition template = template(
                routeItem("R1", 1, EntrySide.DEBIT, "PRODUCT", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"));
        EntryCalculationInput input = input(
                Map.of("PRINCIPAL", new BigDecimal("100.00")),
                Map.of("PRODUCT", new DimensionValue("P01", "个人消费贷")));

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1122", "个人消费贷", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void missingRouteDimensionReturnsError() {
        TemplateDefinition template = template(
                routeItem("R1", 1, EntrySide.DEBIT, "PRODUCT", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.ROUTE_NOT_FOUND));
    }

    @Test
    void missingRouteReturnsError() {
        TemplateDefinition template = template(
                routeItem("R1", 1, EntrySide.DEBIT, "PRODUCT", "PRINCIPAL"));
        EntryCalculationInput input = input(
                Map.of("PRINCIPAL", new BigDecimal("100.00")),
                Map.of("PRODUCT", new DimensionValue("P99", "未知产品")));

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.ROUTE_NOT_FOUND));
    }

    @Test
    void ratioAmountRoundedToTwoDecimals() {
        TemplateDefinition template = template(
                fixedRatio("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL", "0.06"),
                fixedFixed("R2", 2, EntrySide.CREDIT, "2001", "6.01"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.09")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "6.01", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "6.01", "R2")),
                new BigDecimal("6.01"), new BigDecimal("6.01")));
    }

    @Test
    void nullRatioReturnsError() {
        TemplateDefinition template = template(
                fixedRatio("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL", null));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.INVALID_AMOUNT));
    }

    @Test
    void fixedAmountSourceGeneratesEntries() {
        TemplateDefinition template = template(
                fixedFixed("R1", 1, EntrySide.DEBIT, "1001", "50.00"),
                fixedFixed("R2", 2, EntrySide.CREDIT, "2001", "50.00"));
        EntryCalculationInput input = input(Map.of(), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "50.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "50.00", "R2")),
                new BigDecimal("50.00"), new BigDecimal("50.00")));
    }

    @Test
    void nullFixedAmountReturnsError() {
        TemplateDefinition template = template(
                fixedFixed("R1", 1, EntrySide.DEBIT, "1001", null));
        EntryCalculationInput input = input(Map.of(), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.INVALID_AMOUNT));
    }

    @Test
    void balanceEntryComputedLast() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "INTEREST"),
                fixedBalance("R3", 3, EntrySide.CREDIT, "2002"));
        EntryCalculationInput input = input(Map.of(
                "PRINCIPAL", new BigDecimal("100.00"),
                "INTEREST", new BigDecimal("80.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "80.00", "R2"),
                entry(3, EntrySide.CREDIT, "2002", "利息收入", "20.00", "R3")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void debitBalanceEntryComputed() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.CREDIT, "2001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.DEBIT, "1001", "INTEREST"),
                fixedBalance("R3", 3, EntrySide.DEBIT, "1002"));
        EntryCalculationInput input = input(Map.of(
                "PRINCIPAL", new BigDecimal("100.00"),
                "INTEREST", new BigDecimal("80.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.CREDIT, "2001", "贷款", "100.00", "R1"),
                entry(2, EntrySide.DEBIT, "1001", "银行存款", "80.00", "R2"),
                entry(3, EntrySide.DEBIT, "1002", "应收利息", "20.00", "R3")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void multipleBalanceRulesReturnError() {
        TemplateDefinition template = template(
                fixedBalance("R1", 1, EntrySide.DEBIT, "1001"),
                fixedBalance("R2", 2, EntrySide.CREDIT, "2001"));

        CalculationResult result = calculator.calculate(input(Map.of(), Map.of()), template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.MULTIPLE_BALANCE_RULES));
    }

    @Test
    void zeroBalanceSkippedWhenRuleSaysSkip() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"),
                fixedBalance("R3", 3, EntrySide.CREDIT, "2002"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void zeroBalanceKeptWhenRuleDoesNotSkip() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL"),
                fixedBalance("R3", 3, EntrySide.CREDIT, "2002", false));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2"),
                entry(3, EntrySide.CREDIT, "2002", "利息收入", "0.00", "R3")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    @Test
    void assistMappingGeneratesAssists() {
        RuleDefinition debit = new RuleDefinition("R1", 1, EntrySide.DEBIT, SubjectSourceType.FIXED,
                "1001", null, AmountSourceType.ITEM, "PRINCIPAL", null, null, true, null,
                Map.of("CUSTOMER", "CUSTOMER"));
        RuleDefinition credit = fixedItem("R2", 2, EntrySide.CREDIT, "2001", "PRINCIPAL");
        TemplateDefinition template = template(debit, credit);
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")),
                Map.of("CUSTOMER", new DimensionValue("C001", "张三")));

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.success(List.of(
                new CalculatedEntry(1, EntrySide.DEBIT, "1001", "银行存款", new BigDecimal("100.00"),
                        "R1", null, List.of(new Assist("CUSTOMER", "C001", "张三"))),
                entry(2, EntrySide.CREDIT, "2001", "贷款", "100.00", "R2")),
                new BigDecimal("100.00"), new BigDecimal("100.00")));
    }

    private TemplateDefinition template(RuleDefinition... rules) {
        return new TemplateDefinition(1L, "记", null, List.of(rules));
    }

    private RuleDefinition fixedItem(String ruleCode, int lineNo, EntrySide side, String accountCode,
                                     String amountItemCode) {
        return fixedItem(ruleCode, lineNo, side, accountCode, amountItemCode, true);
    }

    private RuleDefinition fixedItem(String ruleCode, int lineNo, EntrySide side, String accountCode,
                                     String amountItemCode, boolean skipIfZero) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.ITEM, amountItemCode, null, null, skipIfZero, null, Map.of());
    }

    private RuleDefinition routeItem(String ruleCode, int lineNo, EntrySide side, String routeDimensionCode,
                                     String amountItemCode) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.ROUTE, null, routeDimensionCode,
                AmountSourceType.ITEM, amountItemCode, null, null, true, null, Map.of());
    }

    private RuleDefinition fixedRatio(String ruleCode, int lineNo, EntrySide side, String accountCode,
                                      String amountItemCode, String ratio) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.RATIO, amountItemCode,
                ratio == null ? null : new BigDecimal(ratio), null, true, null, Map.of());
    }

    private RuleDefinition fixedFixed(String ruleCode, int lineNo, EntrySide side, String accountCode,
                                      String amount) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.FIXED, null, null,
                amount == null ? null : new BigDecimal(amount), true, null, Map.of());
    }

    private RuleDefinition fixedBalance(String ruleCode, int lineNo, EntrySide side, String accountCode) {
        return fixedBalance(ruleCode, lineNo, side, accountCode, true);
    }

    private RuleDefinition fixedBalance(String ruleCode, int lineNo, EntrySide side, String accountCode,
                                        boolean skipIfZero) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.BALANCE, null, null, null, skipIfZero, null, Map.of());
    }

    private EntryCalculationInput input(Map<String, BigDecimal> amounts, Map<String, DimensionValue> dimensions) {
        List<AmountItem> items = amounts.entrySet().stream()
                .map(entry -> new AmountItem(entry.getKey(), entry.getValue()))
                .toList();
        return new EntryCalculationInput(
                new TemplateMatchInput(1L, 1L, "LOAN", "DISBURSED", dimensions), items);
    }

    private CalculatedEntry entry(int lineNo, EntrySide side, String accountCode, String accountName,
                                  String amount, String ruleCode) {
        return new CalculatedEntry(lineNo, side, accountCode, accountName,
                new BigDecimal(amount), ruleCode, null, List.of());
    }

    private static final class MapSubjectResolver implements SubjectResolver {

        private static final Map<String, AccountReference> FIXED = Map.of(
                "1001", new AccountReference("1001", "银行存款"),
                "1002", new AccountReference("1002", "应收利息"),
                "2001", new AccountReference("2001", "贷款"),
                "2002", new AccountReference("2002", "利息收入"));
        private static final Map<String, AccountReference> ROUTES = Map.of(
                "PRODUCT:P01", new AccountReference("1122", "个人消费贷"));

        @Override
        public Optional<AccountReference> resolveFixed(String accountCode) {
            return Optional.ofNullable(FIXED.get(accountCode));
        }

        @Override
        public Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode) {
            return Optional.ofNullable(ROUTES.get(dimensionCode + ":" + dimensionValueCode));
        }
    }
}
