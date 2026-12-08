package com.example.voucher.module.account.infrastructure.entity;

/** acct_account 查询行。 */
public class AcctAccountRow {

    private Long id;
    private Long tenantId;
    private Long acctBookId;
    private String accountCode;
    private String accountName;
    private String parentCode;
    private String balanceDirection;
    private String assistRequired;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getAcctBookId() { return acctBookId; }
    public void setAcctBookId(Long acctBookId) { this.acctBookId = acctBookId; }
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

    public String getParentCode() { return parentCode; }
    public void setParentCode(String parentCode) { this.parentCode = parentCode; }
    public String getBalanceDirection() { return balanceDirection; }
    public void setBalanceDirection(String balanceDirection) { this.balanceDirection = balanceDirection; }
    public String getAssistRequired() { return assistRequired; }
    public void setAssistRequired(String assistRequired) { this.assistRequired = assistRequired; }
}
