package com.example.voucher.module.template.infrastructure.entity;

/** vch_template 查询行。 */
public class VchTemplateRow {

    private Long id;
    private Long acctBookId;
    private String voucherWord;
    private String summaryTemplate;
    private String matchConditions;
    private Integer priority;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAcctBookId() {
        return acctBookId;
    }

    public void setAcctBookId(Long acctBookId) {
        this.acctBookId = acctBookId;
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
}
