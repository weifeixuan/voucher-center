package com.example.voucher.module.voucher.infrastructure.entity;

import java.math.BigDecimal;

/** 推送所需的凭证分录查询行。 */
public class VoucherEntryRow {

    private Integer lineNo;
    private String summary;
    private String accountCode;
    private String accountName;
    private String side;
    private BigDecimal amount;
    private String assistJson;
    private String ruleCode;

    public Integer getLineNo() {
        return lineNo;
    }

    public void setLineNo(Integer lineNo) {
        this.lineNo = lineNo;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getAccountCode() {
        return accountCode;
    }

    public void setAccountCode(String accountCode) {
        this.accountCode = accountCode;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getAssistJson() {
        return assistJson;
    }

    public void setAssistJson(String assistJson) {
        this.assistJson = assistJson;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }
}
