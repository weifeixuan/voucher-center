package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** 设计文档示例的表驱动测试：贷款、融资租赁、比例尾差和不平衡。 */
class EntryCalculationExamplesTest {

    private static final EntryCalculator CALCULATOR = new DefaultEntryCalculator();
    private static final SubjectResolver SUBJECTS = new AccountResolver();

    static Stream<Arguments> examples() {
        return Stream.of(
                Arguments.of("贷款放款",
                        template(
                                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                                fixedBalance("R2", 2, EntrySide.CREDIT, "2001")),
                        input(item("PRINCIPAL", "100000.00")),
                        result(List.of(
                                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100000.00", "R1"),
                                entry(2, EntrySide.CREDIT, "2001", "贷款", "100000.00", "R2")),
                                "100000.00", "100000.00")),
                Arguments.of("融资租赁起租",
                        template(
                                fixedItem("R1", 1, EntrySide.DEBIT, "1301", "LEASE_RECEIVABLE"),
                                fixedItem("R2", 2, EntrySide.CREDIT, "1601", "ASSET_COST"),
                                fixedBalance("R3", 3, EntrySide.CREDIT, "2241")),
                        input(item("LEASE_RECEIVABLE", "1200000.00"), item("ASSET_COST", "1000000.00")),
                        result(List.of(
                                entry(1, EntrySide.DEBIT, "1301", "应收融资租赁款", "1200000.00", "R1"),
                                entry(2, EntrySide.CREDIT, "1601", "融资租赁资产", "1000000.00", "R2"),
                                entry(3, EntrySide.CREDIT, "2241", "未实现融资收益", "200000.00", "R3")),
                                "1200000.00", "1200000.00")),
                Arguments.of("融资租赁收租",
                        template(
                                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "RECEIPT"),
                                fixedItem("R2", 2, EntrySide.CREDIT, "1301", "PRINCIPAL"),
                                fixedItem("R3", 3, EntrySide.CREDIT, "2002", "INTEREST")),
                        input(item("RECEIPT", "110000.00"), item("PRINCIPAL", "100000.00"),
                                item("INTEREST", "10000.00")),
                        result(List.of(
                                entry(1, EntrySide.DEBIT, "1001", "银行存款", "110000.00", "R1"),
                                entry(2, EntrySide.CREDIT, "1301", "应收融资租赁款", "100000.00", "R2"),
                                entry(3, EntrySide.CREDIT, "2002", "利息收入", "10000.00", "R3")),
                                "110000.00", "110000.00")),
                Arguments.of("比例尾差落平衡项",
                        template(
                                fixedRatio("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL", "0.06"),
                                fixedBalance("R2", 2, EntrySide.CREDIT, "2001")),
                        input(item("PRINCIPAL", "100.09")),
                        result(List.of(
                                entry(1, EntrySide.DEBIT, "1001", "银行存款", "6.01", "R1"),
                                entry(2, EntrySide.CREDIT, "2001", "贷款", "6.01", "R2")),
                                "6.01", "6.01")),
                Arguments.of("不平衡时返回合计",
                        template(
                                fixedItem("R1", 1, EntrySide.DEBIT, "1001", "PRINCIPAL"),
                                fixedItem("R2", 2, EntrySide.CREDIT, "2001", "INTEREST")),
                        input(item("PRINCIPAL", "100.00"), item("INTEREST", "90.00")),
                        result(List.of(
                                entry(1, EntrySide.DEBIT, "1001", "银行存款", "100.00", "R1"),
                                entry(2, EntrySide.CREDIT, "2001", "贷款", "90.00", "R2")),
                                "100.00", "90.00"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("examples")
    void designDocumentExamples(String name, TemplateDefinition template, EntryCalculationInput input,
                 CalculationResult expected) {
        assertThat(CALCULATOR.calculate(input, template, SUBJECTS)).isEqualTo(expected);
    }

    private static TemplateDefinition template(RuleDefinition... rules) {
        return new TemplateDefinition(1L, "记", null, List.of(rules));
    }

    private static RuleDefinition fixedItem(String ruleCode, int lineNo, EntrySide side,
                                            String accountCode, String amountItemCode) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.ITEM, amountItemCode, null, null, true, null, Map.of());
    }

    private static RuleDefinition fixedRatio(String ruleCode, int lineNo, EntrySide side,
                                             String accountCode, String amountItemCode, String ratio) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.RATIO, amountItemCode, new BigDecimal(ratio), null, true, null, Map.of());
    }

    private static RuleDefinition fixedBalance(String ruleCode, int lineNo, EntrySide side,
                                               String accountCode) {
        return new RuleDefinition(ruleCode, lineNo, side, SubjectSourceType.FIXED, accountCode, null,
                AmountSourceType.BALANCE, null, null, null, true, null, Map.of());
    }

    private static EntryCalculationInput input(AmountItem... items) {
        return new EntryCalculationInput(
                new TemplateMatchInput(1L, 1L, "LOAN", "DISBURSED", Map.of()), List.of(items));
    }

    private static AmountItem item(String code, String amount) {
        return new AmountItem(code, new BigDecimal(amount));
    }

    private static CalculatedEntry entry(int lineNo, EntrySide side, String accountCode,
                                         String accountName, String amount, String ruleCode) {
        return new CalculatedEntry(lineNo, side, accountCode, accountName,
                new BigDecimal(amount), ruleCode, null, List.of());
    }

    private static CalculationResult result(List<CalculatedEntry> entries, String totalDebit,
                                            String totalCredit) {
        return CalculationResult.success(entries, new BigDecimal(totalDebit), new BigDecimal(totalCredit));
    }

    private static final class AccountResolver implements SubjectResolver {

        private static final Map<String, AccountReference> ACCOUNTS = Map.of(
                "1001", new AccountReference("1001", "银行存款"),
                "1301", new AccountReference("1301", "应收融资租赁款"),
                "1601", new AccountReference("1601", "融资租赁资产"),
                "2001", new AccountReference("2001", "贷款"),
                "2002", new AccountReference("2002", "利息收入"),
                "2241", new AccountReference("2241", "未实现融资收益"));

        @Override
        public Optional<AccountReference> resolveFixed(String accountCode) {
            return Optional.ofNullable(ACCOUNTS.get(accountCode));
        }

        @Override
        public Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode) {
            return Optional.empty();
        }
    }
}
