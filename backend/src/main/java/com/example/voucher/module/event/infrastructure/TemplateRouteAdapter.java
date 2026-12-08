package com.example.voucher.module.event.infrastructure;

import com.example.voucher.module.event.domain.EventSnapshot;
import com.example.voucher.module.event.domain.TemplateRoutePort;
import com.example.voucher.module.event.domain.TemplateRouteResult;
import com.example.voucher.module.event.domain.TenantBookContext;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.DimensionValue;
import com.example.voucher.module.template.domain.DefaultTemplateMatcher;
import com.example.voucher.module.template.domain.MatchCondition;
import com.example.voucher.module.template.domain.MatchResult;
import com.example.voucher.module.template.domain.MatchStatus;
import com.example.voucher.module.template.domain.RuleDefinition;
import com.example.voucher.module.template.domain.TemplateCandidate;
import com.example.voucher.module.template.domain.TemplateDefinition;
import com.example.voucher.module.template.domain.TemplateMatchInput;
import com.example.voucher.module.template.domain.TemplateMatcher;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRuleRow;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 使用模板模块完成事件快照路由的适配器。 */
@Component
public class TemplateRouteAdapter implements TemplateRoutePort {

    private final TemplateMapper templateMapper;
    private final TemplateMatcher templateMatcher;
    private final ObjectMapper objectMapper;

    public TemplateRouteAdapter(TemplateMapper templateMapper, TemplateMatcher templateMatcher,
                                ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.templateMatcher = templateMatcher;
        this.objectMapper = objectMapper;
    }

    @Override
    public TemplateRouteResult route(TenantBookContext context, EventSnapshot snapshot) {
        List<VchTemplateRow> rows = templateMapper.findPublishedByTenant(context.tenantId());
        List<TemplateCandidate> candidates = rows.stream()
                .map(row -> toCandidate(context.tenantId(), row, snapshot))
                .toList();
        TemplateMatchInput input = new TemplateMatchInput(context.tenantId(), context.bookId(),
                snapshot.bizModel(), snapshot.eventType(), toMatchDimensions(snapshot));
        MatchResult match = templateMatcher.match(input, candidates);
        if (match.status() == MatchStatus.NONE) {
            return TemplateRouteResult.notMatched();
        }
        if (match.status() == MatchStatus.CONFLICT) {
            return TemplateRouteResult.conflict("多个模板优先级相同，存在配置冲突");
        }
        Long templateId = match.template().templateId();
        List<VchTemplateRuleRow> ruleRows = templateMapper.findRules(templateId);
        if (ruleRows.isEmpty()) {
            return TemplateRouteResult.conflict("模板没有分录规则");
        }
        VchTemplateRow row = rows.stream()
                .filter(candidate -> candidate.getId().equals(templateId))
                .findFirst()
                .orElseThrow(() -> new BizException(ErrorCode.SYSTEM_ERROR, "模板数据不一致"));
        TemplateDefinition definition = toDefinition(row, ruleRows);
        return TemplateRouteResult.matched(templateId, definition);
    }

    private TemplateCandidate toCandidate(long tenantId, VchTemplateRow row,
                                          EventSnapshot snapshot) {
        return new TemplateCandidate(tenantId, row.getId(), row.getAcctBookId(),
                row.getBizModelCode(), row.getEventTypeCode(),
                parseConditions(row.getMatchConditions()),
                row.getPriority() == null ? 0 : row.getPriority());
    }

    private TemplateDefinition toDefinition(VchTemplateRow row,
                                            List<VchTemplateRuleRow> rules) {
        return new TemplateDefinition(row.getId(), row.getVoucherWord(), row.getSummaryTemplate(),
                rules.stream().map(this::toRule).toList());
    }

    private RuleDefinition toRule(VchTemplateRuleRow row) {
        return new RuleDefinition(row.getRuleCode(), row.getLineNo(),
                EntrySide.valueOf(row.getSide()),
                com.example.voucher.module.template.domain.SubjectSourceType.valueOf(row.getSubjectSourceType()),
                row.getAccountCode(), row.getRouteDimCode(),
                AmountSourceType.valueOf(row.getAmountSourceType()),
                row.getAmountItemCode(), row.getRatio(), row.getFixedAmount(),
                Boolean.TRUE.equals(row.getSkipIfZero()), row.getSummaryTemplate(),
                parseAssistMapping(row.getAssistMapping()));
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

    private Map<String, DimensionValue> toMatchDimensions(EventSnapshot snapshot) {
        return snapshot.dimensionValues().entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,
                        entry -> new DimensionValue(entry.getValue().code(),
                                entry.getValue().name())));
    }
}
