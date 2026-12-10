package com.example.voucher.module.template.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.template.domain.DefaultTemplateMatcher;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.domain.MatchCondition;
import com.example.voucher.module.template.domain.MatchResult;
import com.example.voucher.module.template.domain.MatchStatus;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.TemplateCandidate;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.example.voucher.module.template.service.dto.TrialEntryResponse;
import com.example.voucher.module.template.service.dto.TrialResponse;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.module.voucher.domain.BalanceChecker;
import com.example.voucher.module.voucher.domain.BalanceLine;
import com.example.voucher.module.voucher.domain.BalanceResult;
import com.example.voucher.module.voucher.domain.CalculationError;
import com.example.voucher.module.voucher.domain.CalculationResult;
import com.example.voucher.module.voucher.domain.EntryCalculationInput;
import com.example.voucher.module.voucher.domain.EntryCalculator;
import com.example.voucher.module.voucher.infrastructure.DbSubjectResolver;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class TrialApplicationService {

    private final TemplateMapper templateMapper;
    private final BookMapper bookMapper;
    private final AccountMapper accountMapper;
    private final EntryCalculator entryCalculator;
    private final BalanceChecker balanceChecker;
    private final ObjectMapper objectMapper;

    public TrialApplicationService(TemplateMapper templateMapper, BookMapper bookMapper,
                                   AccountMapper accountMapper, EntryCalculator entryCalculator,
                                   BalanceChecker balanceChecker, ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.bookMapper = bookMapper;
        this.accountMapper = accountMapper;
        this.entryCalculator = entryCalculator;
        this.balanceChecker = balanceChecker;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public TrialResponse trial(Long templateId, Long bookId, LocalDate bizDate,
                               Map<String, BigDecimal> amounts,
                               Map<String, DimensionValue> dimensions) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        if (bookMapper.findById(bookId) == null) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在：" + bookId);
        }
        VchTemplateRow template = templateMapper.findById(templateId);
        if (template == null || !tenantId.equals(template.getTenantId())) {
            throw new BizException(ErrorCode.TEMPLATE_NOT_FOUND, "模板不存在：" + templateId);
        }
        List<TemplateCandidate> candidates = List.of(toCandidate(tenantId, template));
        TemplateMatchInput input = new TemplateMatchInput(tenantId, bookId,
                template.getBizModelCode(), template.getEventTypeCode(), dimensions);
        MatchResult match = new DefaultTemplateMatcher().match(input, candidates);
        if (match.status() != MatchStatus.MATCHED) {
            return failure("示例数据与模板匹配条件不匹配");
        }
        TemplateDefinition definition = toDefinition(template);
        CalculationResult calculation = entryCalculator.calculate(
                new EntryCalculationInput(input, amounts.entrySet().stream()
                        .map(entry -> new com.example.voucher.module.voucher.domain.AmountItem(
                                entry.getKey(), entry.getValue()))
                        .toList()),
                definition,
                new DbSubjectResolver(accountMapper, tenantId, bookId));
        if (calculation.error() != null) {
            return failure(toCalculationMessage(calculation.error()));
        }
        BalanceResult balance = balanceChecker.check(calculation.entries().stream()
                .map(entry -> new BalanceLine(entry.side(), entry.amount()))
                .toList());
        if (!balance.balanced()) {
            return failure("借贷不平衡");
        }
        return new TrialResponse("BALANCED", calculation.totalDebit(),
                calculation.totalCredit(), calculation.entries().stream()
                .map(entry -> new TrialEntryResponse(entry.lineNo(), entry.side().name(),
                        entry.accountCode(), entry.accountName(), entry.amount(),
                        entry.ruleCode(), entry.summary()))
                .toList(), null);
    }

    private TemplateCandidate toCandidate(Long tenantId, VchTemplateRow row) {
        return new TemplateCandidate(tenantId, row.getId(), row.getAcctBookId(),
                row.getBizModelCode(), row.getEventTypeCode(),
                parseConditions(row.getMatchConditions()), row.getPriority());
    }

    private TemplateDefinition toDefinition(VchTemplateRow row) {
        return new TemplateDefinition(row.getId(), row.getVoucherWord(), row.getSummaryTemplate(),
                templateMapper.findRules(row.getId()).stream().map(rule ->
                        new RuleDefinition(rule.getRuleCode(), rule.getLineNo(),
                                com.example.voucher.common.enums.EntrySide.valueOf(rule.getSide()),
                                com.example.voucher.module.template.domain.SubjectSourceType
                                        .valueOf(rule.getSubjectSourceType()),
                                rule.getAccountCode(), rule.getRouteDimCode(),
                                com.example.voucher.module.template.domain.AmountSourceType
                                        .valueOf(rule.getAmountSourceType()),
                                rule.getAmountItemCode(), rule.getRatio(), rule.getFixedAmount(),
                                Boolean.TRUE.equals(rule.getSkipIfZero()), rule.getSummaryTemplate(),
                                parseAssistMapping(rule.getAssistMapping()))).toList());
    }

    private List<MatchCondition> parseConditions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<Map<String, Object>> raw = objectMapper.readValue(json, new TypeReference<>() {
            });
            return raw.stream().map(item -> {
                Object values = item.get("values");
                java.util.Set<String> allowed = values instanceof List<?> list
                        ? list.stream().map(String::valueOf).collect(java.util.stream.Collectors.toSet())
                        : java.util.Set.of();
                return new MatchCondition(String.valueOf(item.get("code")), allowed);
            }).toList();
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "模板匹配条件格式错误");
        }
    }

    private Map<String, String> parseAssistMapping(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "辅助核算映射格式错误");
        }
    }

    private String toCalculationMessage(CalculationError error) {
        return switch (error) {
            case AMOUNT_ITEM_MISSING -> "缺少模板需要的金额项";
            case INVALID_AMOUNT -> "金额不合法";
            case ACCOUNT_NOT_FOUND -> "科目不存在";
            case ROUTE_NOT_FOUND -> "维度路由未配置";
            case MULTIPLE_BALANCE_RULES -> "存在多条平衡规则";
        };
    }

    private TrialResponse failure(String reason) {
        return new TrialResponse("FAILED", null, null, List.of(), reason);
    }
}
