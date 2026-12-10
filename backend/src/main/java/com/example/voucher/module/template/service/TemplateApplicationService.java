package com.example.voucher.module.template.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.enums.BizModel;
import com.example.voucher.common.enums.EntrySide;
import com.example.voucher.common.enums.EventType;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.template.domain.AmountSourceType;
import com.example.voucher.module.template.domain.SubjectSourceType;
import com.example.voucher.module.template.domain.TemplateAccountLookupPort;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRuleRow;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.example.voucher.module.template.service.dto.TemplateCreatedResponse;
import com.example.voucher.module.template.service.dto.TemplateDetailResponse;
import com.example.voucher.module.template.service.dto.TemplateDraftCommand;
import com.example.voucher.module.template.service.dto.TemplateListItemResponse;
import com.example.voucher.module.template.service.dto.TemplateRuleCommand;
import com.example.voucher.module.template.service.dto.TemplateRuleResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 凭证模板的查询、草稿、发布和版本管理。 */
@Service
public class TemplateApplicationService {

    private final TemplateMapper templateMapper;
    private final TemplateAccountLookupPort accountLookupPort;
    private final ObjectMapper objectMapper;

    public TemplateApplicationService(TemplateMapper templateMapper,
                                      TemplateAccountLookupPort accountLookupPort,
                                      ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.accountLookupPort = accountLookupPort;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<TemplateListItemResponse> list(String templateCode, String templateName,
                                                     String bizModelCode, String eventTypeCode,
                                                     Long acctBookId, String status,
                                                     Integer page, Integer size) {
        Long tenantId = requireTenant();
        PageParams params = PageParams.of(page, size);
        List<VchTemplateRow> rows = templateMapper.findPage(tenantId, templateCode, templateName,
                bizModelCode, eventTypeCode, acctBookId, status, params.offset(), params.size());
        long total = templateMapper.countPage(tenantId, templateCode, templateName, bizModelCode,
                eventTypeCode, acctBookId, status);
        return new PageResult<>(rows.stream().map(this::toListItem).toList(), total,
                params.page(), params.size());
    }

    @Transactional(readOnly = true)
    public TemplateDetailResponse detail(Long templateId) {
        VchTemplateRow template = requireTemplate(templateId);
        return new TemplateDetailResponse(template.getId(), template.getTemplateCode(),
                template.getTemplateName(), template.getVersion(), template.getBizModelCode(),
                BizModel.fromCode(template.getBizModelCode()).desc(), template.getEventTypeCode(),
                EventType.fromCode(template.getEventTypeCode()).desc(), template.getAcctBookId(),
                template.getVoucherWord(), template.getMatchConditions(), template.getPriority(),
                template.getSummaryTemplate(), template.getStatus(),
                templateMapper.findRules(template.getId()).stream().map(this::toRuleResponse)
                        .toList());
    }

    @Transactional
    public TemplateCreatedResponse createDraft(TemplateDraftCommand command) {
        Long tenantId = requireTenant();
        validateTemplateHeader(command);
        validateRules(tenantId, command.acctBookId(), command.rules());
        int version = templateMapper.maxVersion(tenantId, command.templateCode()) + 1;
        Map<String, Object> row = templateRow(tenantId, command);
        row.put("templateCode", command.templateCode());
        row.put("version", version);
        row.put("status", "DRAFT");
        templateMapper.insertTemplate(row);
        Long templateId = ((Number) row.get("id")).longValue();
        templateMapper.insertRules(tenantId, templateId, ruleMaps(command.rules()));
        return new TemplateCreatedResponse(templateId);
    }

    @Transactional
    public void updateDraft(Long templateId, TemplateDraftCommand command) {
        Long tenantId = requireTenant();
        VchTemplateRow row = requireDraft(templateId);
        validateTemplateHeader(command);
        validateRules(tenantId, command.acctBookId(), command.rules());
        Map<String, Object> draft = templateRow(tenantId, command);
        draft.put("templateId", row.getId());
        draft.remove("tenantId");
        draft.remove("createBy");
        templateMapper.updateDraft(draft);
        templateMapper.deleteRules(row.getId());
        templateMapper.insertRules(tenantId, row.getId(), ruleMaps(command.rules()));
    }

    @Transactional
    public void publish(Long templateId) {
        Long tenantId = requireTenant();
        VchTemplateRow template = requireDraft(templateId);
        Long publishedId = templateMapper.findPublishedIdByCode(tenantId,
                template.getTemplateCode());
        if (publishedId != null) {
            throw new BizException(ErrorCode.INVALID_STATE, "同一模板编码已有已发布版本");
        }
        try {
            templateMapper.publish(template.getId(), TenantContext.getUserId());
        } catch (DuplicateKeyException error) {
            throw new BizException(ErrorCode.INVALID_STATE, "同一模板编码已有已发布版本");
        }
    }

    @Transactional
    public void disable(Long templateId) {
        requireTenant();
        VchTemplateRow template = requireTemplate(templateId);
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new BizException(ErrorCode.INVALID_STATE, "只有已发布模板可以停用");
        }
        templateMapper.disable(templateId);
    }

    @Transactional
    public TemplateCreatedResponse newVersion(Long templateId) {
        Long tenantId = requireTenant();
        VchTemplateRow origin = requireTemplate(templateId);
        if ("DRAFT".equals(origin.getStatus())) {
            throw new BizException(ErrorCode.INVALID_STATE, "草稿无需创建新版本");
        }
        int version = templateMapper.maxVersion(tenantId, origin.getTemplateCode()) + 1;
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("templateCode", origin.getTemplateCode());
        row.put("templateName", origin.getTemplateName());
        row.put("version", version);
        row.put("bizModelCode", origin.getBizModelCode());
        row.put("eventTypeCode", origin.getEventTypeCode());
        row.put("acctBookId", origin.getAcctBookId());
        row.put("voucherWord", origin.getVoucherWord());
        row.put("matchConditions", origin.getMatchConditions());
        row.put("priority", origin.getPriority());
        row.put("summaryTemplate", origin.getSummaryTemplate());
        row.put("status", "DRAFT");
        row.put("createBy", TenantContext.getUserId());
        templateMapper.insertTemplate(row);
        Long newId = ((Number) row.get("id")).longValue();
        templateMapper.insertRules(tenantId, newId,
                templateMapper.findRules(origin.getId()).stream().map(this::toRuleMap).toList());
        return new TemplateCreatedResponse(newId);
    }

    private Map<String, Object> templateRow(Long tenantId, TemplateDraftCommand command) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("templateName", command.templateName());
        row.put("bizModelCode", command.bizModelCode());
        row.put("eventTypeCode", command.eventTypeCode());
        row.put("acctBookId", command.acctBookId());
        row.put("voucherWord", command.voucherWord());
        row.put("matchConditions", matchConditions(command.matchConditions()));
        row.put("priority", command.priority() == null ? 0 : command.priority());
        row.put("summaryTemplate", command.summaryTemplate());
        row.put("createBy", TenantContext.getUserId());
        return row;
    }

    private void validateTemplateHeader(TemplateDraftCommand command) {
        BizModel.fromCode(command.bizModelCode());
        EventType.fromCode(command.eventTypeCode());
        if (blank(command.templateCode()) || blank(command.templateName())
                || blank(command.voucherWord())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模板编码、名称和凭证字不能为空");
        }
    }

    private void validateRules(Long tenantId, Long bookId, List<TemplateRuleCommand> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模板至少需要一条分录规则");
        }
        Set<String> codes = new HashSet<>();
        Set<Integer> lineNos = new HashSet<>();
        int balanceRules = 0;
        for (TemplateRuleCommand rule : rules) {
            if (blank(rule.ruleCode()) || rule.lineNo() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "规则编码和行序不能为空");
            }
            if (!codes.add(rule.ruleCode()) || !lineNos.add(rule.lineNo())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "规则编码和行序必须唯一");
            }
            enumValue(EntrySide.class, rule.side(), "借贷方向");
            SubjectSourceType subjectSource = enumValue(SubjectSourceType.class,
                    rule.subjectSourceType(), "科目来源");
            AmountSourceType amountSource = enumValue(AmountSourceType.class,
                    rule.amountSourceType(), "金额来源");
            if (subjectSource == SubjectSourceType.FIXED) {
                if (blank(rule.accountCode())) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "固定科目规则必须选择科目");
                }
                if (bookId != null && !accountLookupPort.exists(tenantId, bookId,
                        rule.accountCode())) {
                    throw new BizException(ErrorCode.PARAM_INVALID,
                            "科目不属于当前账套：" + rule.accountCode());
                }
            } else if (blank(rule.routeDimCode())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "路由规则必须选择路由维度");
            }
            switch (amountSource) {
                case ITEM -> requireAmountItem(rule);
                case RATIO -> {
                    requireAmountItem(rule);
                    if (rule.ratio() == null) {
                        throw new BizException(ErrorCode.PARAM_INVALID, "比例规则必须填写比例");
                    }
                }
                case FIXED -> {
                    if (rule.fixedAmount() == null) {
                        throw new BizException(ErrorCode.PARAM_INVALID, "固定金额规则必须填写金额");
                    }
                }
                case BALANCE -> balanceRules++;
            }
        }
        if (balanceRules > 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "每个模板最多一条平衡规则");
        }
    }

    private void requireAmountItem(TemplateRuleCommand rule) {
        if (blank(rule.amountItemCode())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "该金额来源必须选择金额项");
        }
    }

    private List<Map<String, Object>> ruleMaps(List<TemplateRuleCommand> rules) {
        return rules.stream().map(rule -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ruleCode", rule.ruleCode());
            row.put("lineNo", rule.lineNo());
            row.put("side", rule.side());
            row.put("subjectSourceType", rule.subjectSourceType());
            row.put("accountCode", rule.accountCode());
            row.put("routeDimCode", rule.routeDimCode());
            row.put("amountSourceType", rule.amountSourceType());
            row.put("amountItemCode", rule.amountItemCode());
            row.put("ratio", rule.ratio());
            row.put("fixedAmount", rule.fixedAmount());
            row.put("assistMapping", json(rule.assistMapping()));
            row.put("summaryTemplate", rule.summaryTemplate());
            row.put("skipIfZero", Boolean.TRUE.equals(rule.skipIfZero()));
            row.put("createBy", TenantContext.getUserId());
            return row;
        }).toList();
    }

    private Map<String, Object> toRuleMap(VchTemplateRuleRow rule) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("ruleCode", rule.getRuleCode());
        row.put("lineNo", rule.getLineNo());
        row.put("side", rule.getSide());
        row.put("subjectSourceType", rule.getSubjectSourceType());
        row.put("accountCode", rule.getAccountCode());
        row.put("routeDimCode", rule.getRouteDimCode());
        row.put("amountSourceType", rule.getAmountSourceType());
        row.put("amountItemCode", rule.getAmountItemCode());
        row.put("ratio", rule.getRatio());
        row.put("fixedAmount", rule.getFixedAmount());
        row.put("assistMapping", rule.getAssistMapping());
        row.put("summaryTemplate", rule.getSummaryTemplate());
        row.put("skipIfZero", Boolean.TRUE.equals(rule.getSkipIfZero()));
        row.put("createBy", TenantContext.getUserId());
        return row;
    }

    private TemplateListItemResponse toListItem(VchTemplateRow template) {
        return new TemplateListItemResponse(template.getId(), template.getTemplateCode(),
                template.getTemplateName(), template.getVersion(), template.getBizModelCode(),
                BizModel.fromCode(template.getBizModelCode()).desc(), template.getEventTypeCode(),
                EventType.fromCode(template.getEventTypeCode()).desc(), template.getAcctBookId(),
                template.getVoucherWord(), template.getPriority(), template.getSummaryTemplate(),
                template.getStatus());
    }

    private TemplateRuleResponse toRuleResponse(VchTemplateRuleRow rule) {
        return new TemplateRuleResponse(rule.getRuleCode(), rule.getLineNo(), rule.getSide(),
                rule.getSubjectSourceType(), rule.getAccountCode(), rule.getRouteDimCode(),
                rule.getAmountSourceType(), rule.getAmountItemCode(), rule.getRatio(),
                rule.getFixedAmount(), rule.getAssistMapping(), rule.getSummaryTemplate(),
                Boolean.TRUE.equals(rule.getSkipIfZero()));
    }

    private VchTemplateRow requireTemplate(Long templateId) {
        Long tenantId = requireTenant();
        VchTemplateRow template = templateMapper.findById(templateId);
        if (template == null || !tenantId.equals(template.getTenantId())) {
            throw new BizException(ErrorCode.TEMPLATE_NOT_FOUND, "模板不存在：" + templateId);
        }
        return template;
    }

    private VchTemplateRow requireDraft(Long templateId) {
        VchTemplateRow template = requireTemplate(templateId);
        if (!"DRAFT".equals(template.getStatus())) {
            throw new BizException(ErrorCode.INVALID_STATE, "只有草稿可以修改");
        }
        return template;
    }

    private <E extends Enum<E>> E enumValue(Class<E> type, String value, String label) {
        try {
            return Enum.valueOf(type, value);
        } catch (RuntimeException error) {
            throw new BizException(ErrorCode.PARAM_INVALID, label + "不合法：" + value);
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String json(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text.isBlank() ? null : text;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "JSON 格式不合法");
        }
    }

    private String matchConditions(Object value) {
        if (value == null) {
            return "[]";
        }
        try {
            JsonNode root = value instanceof String text
                    ? objectMapper.readTree(text)
                    : objectMapper.valueToTree(value);
            if (!root.isArray()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "匹配条件必须是 JSON 数组");
            }
            for (JsonNode item : root) {
                if (!item.isObject() || !item.hasNonNull("code")
                        || item.get("code").asText().isBlank()
                        || !item.has("values") || !item.get("values").isArray()) {
                    throw new BizException(ErrorCode.PARAM_INVALID,
                            "匹配条件格式必须是 [{code,values}]");
                }
                for (JsonNode allowed : item.get("values")) {
                    if (!allowed.isTextual()) {
                        throw new BizException(ErrorCode.PARAM_INVALID,
                                "匹配条件的 values 必须是字符串数组");
                    }
                }
            }
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException error) {
            throw new BizException(ErrorCode.PARAM_INVALID, "匹配条件不是合法 JSON");
        }
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }
}
