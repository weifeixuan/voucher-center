package com.example.voucher.module.template.infrastructure.entity;

/** vch_template 查询行。 */
public class VchTemplateRow {

    private Long id;
    private Long tenantId;
    private Long acctBookId;
    private String bizModelCode;
    private String eventTypeCode;
    private String voucherWord;
    private String summaryTemplate;
    private String matchConditions;
    private Integer priority;
    private String status;
    private Integer version;
    private String templateCode;
    private String templateName;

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

    public Long getAcctBookId() {
        return acctBookId;
    }

    public void setAcctBookId(Long acctBookId) {
        this.acctBookId = acctBookId;
    }

    public String getBizModelCode() {
        return bizModelCode;
    }

    public void setBizModelCode(String bizModelCode) {
        this.bizModelCode = bizModelCode;
    }

    public String getEventTypeCode() {
        return eventTypeCode;
    }

    public void setEventTypeCode(String eventTypeCode) {
        this.eventTypeCode = eventTypeCode;
    }

    public String getVoucherWord() {
        return voucherWord;
    }

    public void setVoucherWord(String voucherWord) {
        this.voucherWord = voucherWord;
    }

    public String getSummaryTemplate() {
        return summaryTemplate;
    }

    public void setSummaryTemplate(String summaryTemplate) {
        this.summaryTemplate = summaryTemplate;
    }

    public String getMatchConditions() {
        return matchConditions;
    }

    public void setMatchConditions(String matchConditions) {
        this.matchConditions = matchConditions;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }
}
