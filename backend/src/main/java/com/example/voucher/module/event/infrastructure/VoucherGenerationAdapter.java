package com.example.voucher.module.event.infrastructure;

import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.event.domain.EventSnapshot;
import com.example.voucher.module.event.domain.TemplateRouteResult;
import com.example.voucher.module.event.domain.VoucherGenerationPort;
import com.example.voucher.module.event.domain.VoucherGenerationResult;
import com.example.voucher.module.event.domain.VoucherGenerationError;
import com.example.voucher.module.event.domain.TenantBookContext;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import com.example.voucher.module.voucher.domain.AmountItem;
import com.example.voucher.module.voucher.domain.BalanceChecker;
import com.example.voucher.module.voucher.domain.BalanceLine;
import com.example.voucher.module.voucher.domain.BalanceResult;
import com.example.voucher.module.voucher.domain.CalculationError;
import com.example.voucher.module.voucher.domain.CalculationResult;
import com.example.voucher.module.voucher.domain.EntryCalculationInput;
import com.example.voucher.module.voucher.domain.EntryCalculator;
import com.example.voucher.module.voucher.infrastructure.DbSubjectResolver;
import com.example.voucher.module.voucher.infrastructure.mapper.VoucherMapper;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 使用 voucher 和 account 模块生成并保存凭证的适配器。 */
@Component
public class VoucherGenerationAdapter implements VoucherGenerationPort {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final AccountMapper accountMapper;
    private final BookMapper bookMapper;
    private final VoucherMapper voucherMapper;
    private final EntryCalculator entryCalculator;
    private final BalanceChecker balanceChecker;
    private final ObjectMapper objectMapper;

    public VoucherGenerationAdapter(AccountMapper accountMapper, BookMapper bookMapper,
                                    VoucherMapper voucherMapper,
                                    EntryCalculator entryCalculator, BalanceChecker balanceChecker,
                                    ObjectMapper objectMapper) {
        this.accountMapper = accountMapper;
        this.bookMapper = bookMapper;
        this.voucherMapper = voucherMapper;
        this.entryCalculator = entryCalculator;
        this.balanceChecker = balanceChecker;
        this.objectMapper = objectMapper;
    }

    @Override
    public VoucherGenerationResult generate(long eventId, TenantBookContext context, EventSnapshot snapshot,
                                            TemplateRouteResult route) {
        TemplateDefinition definition = route.template();
        EntryCalculationInput calculationInput = new EntryCalculationInput(
                new TemplateMatchInput(
                        context.tenantId(), context.bookId(), snapshot.bizModel(),
                        snapshot.eventType(), toMatchDimensions(snapshot)),
                toAmountItems(snapshot));
        DbSubjectResolver subjectResolver = new DbSubjectResolver(
                accountMapper, context.tenantId(), context.bookId());
        CalculationResult calculation = entryCalculator.calculate(
                calculationInput, definition, subjectResolver);
        if (calculation.error() != null) {
            return VoucherGenerationResult.failure(toGenerationError(calculation.error()));
        }

        BalanceResult balance = balanceChecker.check(calculation.entries().stream()
                .map(entry -> new BalanceLine(entry.side(), entry.amount()))
                .toList());
        if (!balance.balanced()) {
            return VoucherGenerationResult.failure(VoucherGenerationError.UNBALANCED);
        }

        LocalDate bizDate = snapshot.bizDate();
        bookMapper.lockBook(context.bookId());
        String voucherNo = nextVoucherNo(context.tenantId(), context.bookId(),
                definition.voucherWord(), bizDate);
        long voucherId = insertVoucher(context, eventId, route.templateId(), definition,
                calculation, voucherNo, bizDate);
        insertEntries(context, voucherId, calculation.entries());
        return VoucherGenerationResult.success(voucherId, voucherNo);
    }

    private String nextVoucherNo(long tenantId, long bookId, String voucherWord, LocalDate bizDate) {
        String prefix = voucherWord + "-" + bizDate.format(MONTH) + "-";
        String max = voucherMapper.findMaxVoucherNo(tenantId, bookId, prefix);
        int sequence = max == null ? 1 : Integer.parseInt(max.substring(prefix.length())) + 1;
        return prefix + String.format("%04d", sequence);
    }

    private long insertVoucher(TenantBookContext context,
                               long eventId, Long templateId, TemplateDefinition definition,
                               CalculationResult calculation, String voucherNo, LocalDate bizDate) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", context.tenantId());
        row.put("acctBookId", context.bookId());
        row.put("eventId", eventId);
        row.put("templateId", templateId);
        row.put("voucherNo", voucherNo);
        row.put("voucherWord", definition.voucherWord());
        row.put("postingDate", bizDate);
        row.put("totalDebit", calculation.totalDebit());
        row.put("totalCredit", calculation.totalCredit());
        row.put("entryCount", calculation.entries().size());
        row.put("summary", definition.summaryTemplate());
        voucherMapper.insertVoucher(row);
        return ((Number) row.get("id")).longValue();
    }

    private void insertEntries(TenantBookContext context, long voucherId,
                               List<com.example.voucher.module.voucher.domain.CalculatedEntry> entries) {
        List<Map<String, Object>> rows = entries.stream()
                .map(entry -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("tenantId", context.tenantId());
                    row.put("voucherId", voucherId);
                    row.put("lineNo", entry.lineNo());
                    row.put("summary", entry.summary());
                    row.put("accountCode", entry.accountCode());
                    row.put("accountName", entry.accountName());
                    row.put("side", entry.side().name());
                    row.put("amount", entry.amount());
                    row.put("assistJson", writeJson(entry.assists()));
                    row.put("ruleCode", entry.ruleCode());
                    return row;
                })
                .toList();
        voucherMapper.insertEntries(rows);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "分录序列化失败");
        }
    }

    private VoucherGenerationError toGenerationError(CalculationError error) {
        return VoucherGenerationError.valueOf(error.name());
    }

    private Map<String, DimensionValue> toMatchDimensions(EventSnapshot snapshot) {
        return snapshot.dimensionValues().entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,
                        entry -> new DimensionValue(entry.getValue().code(),
                                entry.getValue().name())));
    }

    private List<AmountItem> toAmountItems(EventSnapshot snapshot) {
        return snapshot.amounts().stream()
                .map(amount -> new AmountItem(amount.item(), amount.amount()))
                .toList();
    }
}
