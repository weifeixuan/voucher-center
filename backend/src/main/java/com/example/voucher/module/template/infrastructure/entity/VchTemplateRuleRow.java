package com.example.voucher.module.template.infrastructure.entity;

import java.math.BigDecimal;

/** vch_template_rule 查询行。 */
public class VchTemplateRuleRow {

    private Long id;
    private Long tenantId;
    private Long templateId;
    private String ruleCode;
    private Integer lineNo;
    private String side;
    private String subjectSourceType;
    private String accountCode;
    private String routeDimCode;
    private String amountSourceType;
    private String amountItemCode;
    private BigDecimal ratio;
    private BigDecimal fixedAmount;
    private String assistMapping;
    private String summaryTemplate;
    private Boolean skipIfZero;

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public Integer getLineNo() {
        return lineNo;
    }

    public void setLineNo(Integer lineNo) {
        this.lineNo = lineNo;
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
    }

    public String getSubjectSourceType() {
        return subjectSourceType;
    }

    public void setSubjectSourceType(String subjectSourceType) {
        this.subjectSourceType = subjectSourceType;
    }

    public String getAccountCode() {
        return accountCode;
    }

    public void setAccountCode(String accountCode) {
        this.accountCode = accountCode;
    }

    public String getRouteDimCode() {
        return routeDimCode;
    }

    public void setRouteDimCode(String routeDimCode) {
        this.routeDimCode = routeDimCode;
    }

    public String getAmountSourceType() {
        return amountSourceType;
    }

    public void setAmountSourceType(String amountSourceType) {
        this.amountSourceType = amountSourceType;
    }

    public String getAmountItemCode() {
        return amountItemCode;
    }

    public void setAmountItemCode(String amountItemCode) {
        this.amountItemCode = amountItemCode;
    }

    public BigDecimal getRatio() {
        return ratio;
    }

    public void setRatio(BigDecimal ratio) {
        this.ratio = ratio;
    }

    public BigDecimal getFixedAmount() {
        return fixedAmount;
    }

    public void setFixedAmount(BigDecimal fixedAmount) {
        this.fixedAmount = fixedAmount;
    }

    public String getAssistMapping() {
        return assistMapping;
    }

    public void setAssistMapping(String assistMapping) {
        this.assistMapping = assistMapping;
    }

    public String getSummaryTemplate() {
        return summaryTemplate;
    }

    public void setSummaryTemplate(String summaryTemplate) {
        this.summaryTemplate = summaryTemplate;
    }

    public Boolean getSkipIfZero() {
        return skipIfZero;
    }

    public void setSkipIfZero(Boolean skipIfZero) {
        this.skipIfZero = skipIfZero;
    }
}
