package com.example.voucher.module.template.service;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.template.infrastructure.entity.VchTemplateRow;
import com.example.voucher.module.template.infrastructure.mapper.TemplateMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TemplateApplicationService {

    private final TemplateMapper templateMapper;
    private final ObjectMapper objectMapper;

    public TemplateApplicationService(TemplateMapper templateMapper,
                                      ObjectMapper objectMapper) {
        this.templateMapper = templateMapper;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> list() {
        Long tenantId = requireTenant();
        return templateMapper.findByTenant(tenantId).stream()
                .map(this::toSummary)
                .toList();
    }

    public Map<String, Object> detail(Long templateId) {
        VchTemplateRow template = requireTemplate(templateId);
        Map<String, Object> row = toSummary(template);
        row.put("rules", templateMapper.findRules(template.getId()).stream()
                .map(rule -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("ruleCode", rule.getRuleCode());
                    item.put("lineNo", rule.getLineNo());
                    item.put("side", rule.getSide());
                    item.put("subjectSourceType", rule.getSubjectSourceType());
                    item.put("accountCode", rule.getAccountCode());
                    item.put("routeDimCode", rule.getRouteDimCode());
                    item.put("amountSourceType", rule.getAmountSourceType());
                    item.put("amountItemCode", rule.getAmountItemCode());
                    item.put("ratio", rule.getRatio());
                    item.put("fixedAmount", rule.getFixedAmount());
                    item.put("assistMapping", rule.getAssistMapping());
                    item.put("summaryTemplate", rule.getSummaryTemplate());
                    item.put("skipIfZero", rule.getSkipIfZero());
                    return item;
                }).toList());
        return row;
    }

    @Transactional
    public Long createDraft(Map<String, Object> template, List<Map<String, Object>> rules) {
        Long tenantId = requireTenant();
        String templateCode = text(template.get("templateCode"));
        int version = templateMapper.maxVersion(tenantId, templateCode) + 1;
        Map<String, Object> row = new LinkedHashMap<>(template);
        row.put("matchConditions", json(template.get("matchConditions")));
        row.put("tenantId", tenantId);
        row.put("version", version);
        row.put("status", "DRAFT");
        row.put("createBy", TenantContext.getUserId());
        templateMapper.insertTemplate(row);
        Long templateId = ((Number) row.get("id")).longValue();
        saveRules(tenantId, templateId, rules);
        return templateId;
    }

    @Transactional
    public void updateDraft(Long templateId, Map<String, Object> template,
                            List<Map<String, Object>> rules) {
        Long tenantId = requireTenant();
        VchTemplateRow row = requireDraft(templateId);
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("templateId", row.getId());
        draft.put("templateName", text(template.get("templateName")));
        draft.put("bizModelCode", text(template.get("bizModelCode")));
        draft.put("eventTypeCode", text(template.get("eventTypeCode")));
        draft.put("acctBookId", template.get("acctBookId"));
        draft.put("voucherWord", text(template.get("voucherWord")));
        draft.put("matchConditions", json(template.get("matchConditions")));
        draft.put("priority", integer(template.get("priority"), 0));
        draft.put("summaryTemplate", text(template.get("summaryTemplate")));
        templateMapper.updateDraft(draft);
        templateMapper.deleteRules(row.getId());
        saveRules(tenantId, row.getId(), rules);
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
        templateMapper.publish(template.getId(), TenantContext.getUserId());
    }

    @Transactional
    public void disable(Long templateId) {
        requireTenant();
        requireStatus(templateId, "PUBLISHED");
        templateMapper.disable(templateId);
    }

    @Transactional
    public Long newVersion(Long templateId) {
        Long tenantId = requireTenant();
        VchTemplateRow origin = requireTemplate(templateId);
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
        row.put("matchConditions", json(origin.getMatchConditions()));
        row.put("priority", origin.getPriority());
        row.put("summaryTemplate", origin.getSummaryTemplate());
        row.put("status", "DRAFT");
        row.put("createBy", TenantContext.getUserId());
        templateMapper.insertTemplate(row);
        Long newId = ((Number) row.get("id")).longValue();
        List<Map<String, Object>> rules = templateMapper.findRules(origin.getId()).stream()
                .map(rule -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("ruleCode", rule.getRuleCode());
                    item.put("lineNo", rule.getLineNo());
                    item.put("side", rule.getSide());
                    item.put("subjectSourceType", rule.getSubjectSourceType());
                    item.put("accountCode", rule.getAccountCode());
                    item.put("routeDimCode", rule.getRouteDimCode());
                    item.put("amountSourceType", rule.getAmountSourceType());
                    item.put("amountItemCode", rule.getAmountItemCode());
                    item.put("ratio", rule.getRatio());
                    item.put("fixedAmount", rule.getFixedAmount());
                    item.put("assistMapping", rule.getAssistMapping());
                    item.put("summaryTemplate", rule.getSummaryTemplate());
                    item.put("skipIfZero", rule.getSkipIfZero());
                    item.put("createBy", TenantContext.getUserId());
                    return item;
                }).toList();
        templateMapper.insertRules(tenantId, newId, rules);
        return newId;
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

    private void requireStatus(Long templateId, String expected) {
        VchTemplateRow template = requireTemplate(templateId);
        if (!expected.equals(template.getStatus())) {
            throw new BizException(ErrorCode.INVALID_STATE, "模板状态不正确");
        }
    }

    private void saveRules(Long tenantId, Long templateId, List<Map<String, Object>> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模板至少需要一条分录规则");
        }
        templateMapper.insertRules(tenantId, templateId, rules.stream()
                .peek(item -> {
                    if (item.get("assistMapping") instanceof Map<?, ?> map) {
                        item.put("assistMapping", writeJson(map));
                    }
                })
                .toList());
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private int integer(Object value, int defaultValue) {
        return value instanceof Number number ? number.intValue() : defaultValue;
    }

    private String json(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text && (text.isBlank() || text.startsWith("{")
                || text.startsWith("["))) {
            return value == null ? null : String.valueOf(value);
        }
        return writeJson(value);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "模板配置序列化失败");
        }
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }

    private Map<String, Object> toSummary(VchTemplateRow template) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", template.getId());
        row.put("templateCode", template.getTemplateCode());
        row.put("templateName", template.getTemplateName());
        row.put("version", template.getVersion());
        row.put("bizModelCode", template.getBizModelCode());
        row.put("eventTypeCode", template.getEventTypeCode());
        row.put("acctBookId", template.getAcctBookId());
        row.put("voucherWord", template.getVoucherWord());
        row.put("matchConditions", template.getMatchConditions());
        row.put("priority", template.getPriority());
        row.put("summaryTemplate", template.getSummaryTemplate());
        row.put("status", template.getStatus());
        return row;
    }
}
