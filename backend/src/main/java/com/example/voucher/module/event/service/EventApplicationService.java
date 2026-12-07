package com.example.voucher.module.event.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import com.example.voucher.module.account.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.event.controller.dto.EventPushRequest;
import com.example.voucher.module.event.controller.dto.EventResultResponse;
import com.example.voucher.module.event.infrastructure.entity.BizEventRow;
import com.example.voucher.module.event.infrastructure.mapper.BizEventMapper;
import com.example.voucher.module.push.infrastructure.mapper.PushTaskMapper;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.domain.MatchCondition;
import com.example.voucher.module.template.domain.MatchResult;
import com.example.voucher.module.template.domain.MatchStatus;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateCandidate;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import com.example.voucher.module.template.domain.TemplateMatcher;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRuleRow;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.example.voucher.module.tenant.infrastructure.entity.TenantEntity;
import com.example.voucher.module.tenant.infrastructure.mapper.TenantMapper;
import com.example.voucher.module.voucher.domain.AccountReference;
import com.example.voucher.module.voucher.domain.AmountItem;
import com.example.voucher.module.voucher.domain.BalanceChecker;
import com.example.voucher.module.voucher.domain.BalanceLine;
import com.example.voucher.module.voucher.domain.BalanceResult;
import com.example.voucher.module.voucher.domain.CalculatedEntry;
import com.example.voucher.module.voucher.domain.CalculationError;
import com.example.voucher.module.voucher.domain.CalculationResult;
import com.example.voucher.module.voucher.domain.EntryCalculationInput;
import com.example.voucher.module.voucher.domain.EntryCalculator;
import com.example.voucher.module.voucher.domain.SubjectResolver;
import com.example.voucher.module.voucher.infrastructure.mapper.VoucherMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EventApplicationService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final TenantMapper tenantMapper;
    private final AccountMapper accountMapper;
    private final TemplateMapper templateMapper;
    private final BizEventMapper bizEventMapper;
    private final VoucherMapper voucherMapper;
    private final PushTaskMapper pushTaskMapper;
    private final ObjectMapper objectMapper;
    private final TemplateMatcher templateMatcher;
    private final EntryCalculator entryCalculator;
    private final BalanceChecker balanceChecker;

    public EventApplicationService(TenantMapper tenantMapper, AccountMapper accountMapper,
                                   TemplateMapper templateMapper, BizEventMapper bizEventMapper,
                                   VoucherMapper voucherMapper, PushTaskMapper pushTaskMapper,
                                   ObjectMapper objectMapper, TemplateMatcher templateMatcher,
                                   EntryCalculator entryCalculator, BalanceChecker balanceChecker) {
        this.tenantMapper = tenantMapper;
        this.accountMapper = accountMapper;
        this.templateMapper = templateMapper;
        this.bizEventMapper = bizEventMapper;
        this.voucherMapper = voucherMapper;
        this.pushTaskMapper = pushTaskMapper;
        this.objectMapper = objectMapper;
        this.templateMatcher = templateMatcher;
        this.entryCalculator = entryCalculator;
        this.balanceChecker = balanceChecker;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EventResultResponse push(EventPushRequest request) {
        validateRequest(request);
        TenantEntity tenant = TenantContext.runWithoutTenant(
                () -> tenantMapper.findByCode(request.tenantCode()));
        if (tenant == null || !"ENABLED".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.TENANT_NOT_FOUND, "租户不存在或已停用：" + request.tenantCode());
        }
        TenantContext.set(tenant.getId(), null);
        try {
            tenantMapper.findByIdForUpdate(tenant.getId());
            BizEventRow existing = bizEventMapper.findByKey(
                    tenant.getId(), request.sourceSystem(), request.sourceEventNo());
            if (existing != null) {
                if ("GENERATED".equals(existing.getStatus()) || "REVERSED".equals(existing.getStatus())) {
                    String voucherNo = voucherMapper.findVoucherNoByEventId(tenant.getId(), existing.getId());
                    return new EventResultResponse(request.sourceSystem(), request.sourceEventNo(),
                            existing.getStatus(), voucherNo, "");
                }
            }
            AcctBookRow book = accountMapper.findBook(tenant.getId(), request.bookCode());
            if (book == null || !"ENABLED".equals(book.getStatus())) {
                throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在或已停用：" + request.bookCode());
            }
            if (existing != null) {
                return process(tenant.getId(), book, existing.getId(), request);
            }
            Map<String, Object> eventRow = new LinkedHashMap<>();
            eventRow.put("tenantId", tenant.getId());
            eventRow.put("sourceSystem", request.sourceSystem());
            eventRow.put("sourceEventNo", request.sourceEventNo());
            eventRow.put("bizModel", request.bizModel());
            eventRow.put("eventType", request.eventType());
            eventRow.put("bookId", book.getId());
            eventRow.put("docType", request.docType());
            eventRow.put("docNo", request.docNo());
            eventRow.put("bizDate", request.bizDate());
            eventRow.put("amountsJson", writeJson(request.amounts()));
            eventRow.put("dimsJson", writeJson(request.dimensions() == null ? List.of() : request.dimensions()));
            eventRow.put("rawPayload", writeJson(request));
            bizEventMapper.insert(eventRow);
            long eventId = ((Number) eventRow.get("id")).longValue();
            return process(tenant.getId(), book, eventId, request);
        } finally {
            TenantContext.clear();
        }
    }

    @Transactional(readOnly = true)
    public EventResultResponse query(String tenantCode, String sourceSystem, String sourceEventNo) {
        TenantEntity tenant = TenantContext.runWithoutTenant(() -> tenantMapper.findByCode(tenantCode));
        if (tenant == null || !"ENABLED".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.TENANT_NOT_FOUND, "租户不存在或已停用：" + tenantCode);
        }
        TenantContext.set(tenant.getId(), null);
        try {
            BizEventRow event = bizEventMapper.findByKey(tenant.getId(), sourceSystem, sourceEventNo);
            if (event == null) {
                throw new BizException(ErrorCode.EVENT_NOT_FOUND, "事件不存在：" + sourceEventNo);
            }
            String status = event.getStatus();
            String voucherNo = "GENERATED".equals(status) || "REVERSED".equals(status)
                    ? voucherMapper.findVoucherNoByEventId(tenant.getId(), event.getId())
                    : "";
            return new EventResultResponse(sourceSystem, sourceEventNo, status, voucherNo,
                    event.getErrorMsg() == null ? "" : event.getErrorMsg());
        } finally {
            TenantContext.clear();
        }
    }

    private EventResultResponse process(long tenantId, AcctBookRow book, long eventId,
                                        EventPushRequest request) {
        List<VchTemplateRow> templateRows = templateMapper.findPublishedCandidates(
                tenantId, book.getId(), request.bizModel(), request.eventType());
        List<TemplateCandidate> candidates = templateRows.stream()
                .map(row -> toCandidate(tenantId, row, request))
                .toList();
        TemplateMatchInput matchInput = new TemplateMatchInput(tenantId, book.getId(),
                request.bizModel(), request.eventType(), toDimensions(request.dimensions()));
        MatchResult match = templateMatcher.match(matchInput, candidates);
        if (match.status() == MatchStatus.NONE) {
            String message = "没有匹配到模板";
            bizEventMapper.updateResult(eventId, "NOT_MATCHED", null, message);
            return failed(request, "NOT_MATCHED", message);
        }
        if (match.status() == MatchStatus.CONFLICT) {
            String message = "多个模板优先级相同，存在配置冲突";
            bizEventMapper.updateResult(eventId, "FAILED", null, message);
            return failed(request, "FAILED", message);
        }
        TemplateCandidate template = match.template();
        VchTemplateRow matchedRow = templateRows.stream()
                .filter(row -> row.getId().equals(template.templateId()))
                .findFirst()
                .orElseThrow(() -> new BizException(ErrorCode.SYSTEM_ERROR, "模板数据不一致"));
        List<VchTemplateRuleRow> ruleRows = templateMapper.findRules(template.templateId());
        if (ruleRows.isEmpty()) {
            String message = "模板没有分录规则";
            bizEventMapper.updateResult(eventId, "FAILED", template.templateId(), message);
            return failed(request, "FAILED", message);
        }
        TemplateDefinition definition = toDefinition(matchedRow, ruleRows);
        List<AmountItem> amountItems = request.amounts().stream()
                .map(amount -> new AmountItem(amount.item(), amount.amount()))
                .toList();
        EntryCalculationInput calculationInput = new EntryCalculationInput(matchInput, amountItems);
        SubjectResolver subjectResolver = new DbSubjectResolver(tenantId, book.getId());
        CalculationResult calculation = entryCalculator.calculate(calculationInput, definition, subjectResolver);
        if (calculation.error() != null) {
            String message = "生成分录失败：" + calculationErrorMessage(calculation.error());
            bizEventMapper.updateResult(eventId, "FAILED", template.templateId(), message);
            return failed(request, "FAILED", message);
        }
        BalanceResult balance = balanceChecker.check(calculation.entries().stream()
                .map(entry -> new BalanceLine(entry.side(), entry.amount()))
                .toList());
        if (!balance.balanced()) {
            String message = "借贷不平衡：" + balance.error();
            bizEventMapper.updateResult(eventId, "FAILED", template.templateId(), message);
            return failed(request, "FAILED", message);
        }
        accountMapper.lockBook(book.getId());
        String voucherNo = nextVoucherNo(tenantId, book.getId(), definition.voucherWord(), request);
        Map<String, Object> voucherRow = new LinkedHashMap<>();
        voucherRow.put("tenantId", tenantId);
        voucherRow.put("acctBookId", book.getId());
        voucherRow.put("eventId", eventId);
        voucherRow.put("templateId", template.templateId());
        voucherRow.put("voucherNo", voucherNo);
        voucherRow.put("voucherWord", definition.voucherWord());
        voucherRow.put("postingDate", request.bizDate());
        voucherRow.put("totalDebit", calculation.totalDebit());
        voucherRow.put("totalCredit", calculation.totalCredit());
        voucherRow.put("entryCount", calculation.entries().size());
        voucherRow.put("summary", definition.summaryTemplate());
        voucherMapper.insertVoucher(voucherRow);
        long voucherId = ((Number) voucherRow.get("id")).longValue();
        List<Map<String, Object>> entryRows = calculation.entries().stream()
                .map(entry -> toEntryRow(tenantId, voucherId, entry))
                .toList();
        voucherMapper.insertEntries(entryRows);
        Map<String, Object> taskRow = new LinkedHashMap<>();
        taskRow.put("tenantId", tenantId);
        taskRow.put("voucherId", voucherId);
        taskRow.put("requestNo", voucherNo);
        pushTaskMapper.insert(taskRow);
        bizEventMapper.updateResult(eventId, "GENERATED", template.templateId(), null);
        return new EventResultResponse(request.sourceSystem(), request.sourceEventNo(),
                "GENERATED", voucherNo, "");
    }

    private EventResultResponse failed(EventPushRequest request, String status, String message) {
        return new EventResultResponse(request.sourceSystem(), request.sourceEventNo(), status, "", message);
    }

    private TemplateCandidate toCandidate(long tenantId, VchTemplateRow row, EventPushRequest request) {
        return new TemplateCandidate(tenantId, row.getId(), row.getAcctBookId(),
                request.bizModel(), request.eventType(),
                parseConditions(row.getMatchConditions()),
                row.getPriority() == null ? 0 : row.getPriority());
    }

    private TemplateDefinition toDefinition(VchTemplateRow row, List<VchTemplateRuleRow> rules) {
        return new TemplateDefinition(row.getId(), row.getVoucherWord(), row.getSummaryTemplate(),
                rules.stream().map(this::toRule).toList());
    }

    private RuleDefinition toRule(VchTemplateRuleRow row) {
        return new RuleDefinition(row.getRuleCode(), row.getLineNo(),
                EntrySide.valueOf(row.getSide()),
                SubjectSourceType.valueOf(row.getSubjectSourceType()),
                row.getAccountCode(), row.getRouteDimCode(),
                AmountSourceType.valueOf(row.getAmountSourceType()),
                row.getAmountItemCode(), row.getRatio(), row.getFixedAmount(),
                Boolean.TRUE.equals(row.getSkipIfZero()), row.getSummaryTemplate(),
                parseAssistMapping(row.getAssistMapping()));
    }

    private String nextVoucherNo(long tenantId, long bookId, String voucherWord, EventPushRequest request) {
        String prefix = voucherWord + "-" + request.bizDate().format(MONTH) + "-";
        String max = voucherMapper.findMaxVoucherNo(tenantId, bookId, prefix);
        int sequence = max == null ? 1 : Integer.parseInt(max.substring(prefix.length())) + 1;
        return prefix + String.format("%04d", sequence);
    }

    private String calculationErrorMessage(CalculationError error) {
        return switch (error) {
            case AMOUNT_ITEM_MISSING -> "缺少模板需要的金额项";
            case INVALID_AMOUNT -> "金额不合法";
            case ACCOUNT_NOT_FOUND -> "科目不存在";
            case ROUTE_NOT_FOUND -> "维度路由未配置";
            case MULTIPLE_BALANCE_RULES -> "存在多条平衡规则";
        };
    }

    private Map<String, Object> toEntryRow(long tenantId, long voucherId, CalculatedEntry entry) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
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
    }

    private Map<String, DimensionValue> toDimensions(List<EventPushRequest.DimensionRequest> dimensions) {
        if (dimensions == null) {
            return Map.of();
        }
        return dimensions.stream().collect(Collectors.toMap(
                EventPushRequest.DimensionRequest::code,
                dimension -> new DimensionValue(dimension.valueCode(), dimension.valueName()),
                (first, second) -> first,
                LinkedHashMap::new));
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
                Set<String> allowed = values instanceof List<?> list
                        ? list.stream().map(String::valueOf).collect(Collectors.toSet())
                        : Set.of();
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

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "请求序列化失败");
        }
    }

    private void validateRequest(EventPushRequest request) {
        if (request.refEventNo() != null && !request.refEventNo().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "红冲事件暂不支持");
        }
        Set<String> items = new HashSet<>();
        for (EventPushRequest.AmountRequest amount : request.amounts()) {
            if (!items.add(amount.item())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "金额项重复：" + amount.item());
            }
        }
        Set<String> dimensions = new HashSet<>();
        if (request.dimensions() != null) {
            for (EventPushRequest.DimensionRequest dimension : request.dimensions()) {
                if (!dimensions.add(dimension.code())) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "维度重复：" + dimension.code());
                }
            }
        }
    }

    private final class DbSubjectResolver implements SubjectResolver {

        private final long tenantId;
        private final long bookId;

        private DbSubjectResolver(long tenantId, long bookId) {
            this.tenantId = tenantId;
            this.bookId = bookId;
        }

        @Override
        public Optional<AccountReference> resolveFixed(String accountCode) {
            AcctAccountRow account = accountMapper.findAccount(tenantId, bookId, accountCode);
            return account == null
                    ? Optional.empty()
                    : Optional.of(new AccountReference(account.getAccountCode(), account.getAccountName()));
        }

        @Override
        public Optional<AccountReference> resolveRoute(String dimensionCode, String dimensionValueCode) {
            AcctAccountRouteRow route = accountMapper.findRoute(tenantId, bookId,
                    dimensionCode, dimensionValueCode);
            if (route == null) {
                return Optional.empty();
            }
            AcctAccountRow account = accountMapper.findAccount(tenantId, bookId, route.getAccountCode());
            return account == null
                    ? Optional.empty()
                    : Optional.of(new AccountReference(account.getAccountCode(), account.getAccountName()));
        }
    }
}
