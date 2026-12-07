package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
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
    void 固定科目按金额项生成分录并汇总() {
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
    void 规则乱序时按行号输出() {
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
    void 金额项缺失时返回错误() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of(), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.AMOUNT_ITEM_MISSING));
    }

    @Test
    void 固定科目不存在时返回错误() {
        TemplateDefinition template = template(
                fixedItem("R1", 1, EntrySide.DEBIT, "9999", "PRINCIPAL"));
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.ACCOUNT_NOT_FOUND));
    }

    @Test
    void 金额为零且规则要求跳过时不生成分录() {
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
    void 金额为零但规则不跳过时仍生成分录() {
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
    void 金额项原样使用不四舍五入() {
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
    void 规则方向为空时返回错误() {
        RuleDefinition rule = new RuleDefinition("R1", 1, null, SubjectSourceType.FIXED, "1001", null,
                AmountSourceType.ITEM, "PRINCIPAL", null, null, true, null);
        TemplateDefinition template = template(rule);
        EntryCalculationInput input = input(Map.of("PRINCIPAL", new BigDecimal("100.00")), Map.of());

        CalculationResult result = calculator.calculate(input, template, subjectResolver);

        assertThat(result).isEqualTo(CalculationResult.failure(CalculationError.INVALID_AMOUNT));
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
                AmountSourceType.ITEM, amountItemCode, null, null, skipIfZero, null);
    }

    private EntryCalculationInput input(Map<String, BigDecimal> amounts, Map<String, String> dimensions) {
        return new EntryCalculationInput(
                new TemplateMatchInput(1L, 1L, "LOAN", "DISBURSED", dimensions), amounts);
    }

    private CalculatedEntry entry(int lineNo, EntrySide side, String accountCode, String accountName,
                                  String amount, String ruleCode) {
        return new CalculatedEntry(lineNo, side, accountCode, accountName,
                new BigDecimal(amount), ruleCode, null, List.of());
    }

    private static final class MapSubjectResolver implements SubjectResolver {

        private static final Map<String, AccountReference> FIXED = Map.of(
                "1001", new AccountReference("1001", "银行存款"),
                "2001", new AccountReference("2001", "贷款"));

        @Override
        public Optional<AccountReference> resolveFixed(String accountCode) {
            return Optional.ofNullable(FIXED.get(accountCode));
        }

        @Override
        public Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode) {
            return Optional.empty();
        }
    }
}
