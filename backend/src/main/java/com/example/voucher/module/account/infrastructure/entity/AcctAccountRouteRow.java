package com.example.voucher.module.account.infrastructure.entity;

/** acct_account_route 查询行。 */
public class AcctAccountRouteRow {

    private Long id;
    private Long tenantId;
    private Long acctBookId;
    private String routeDimCode;
    private String dimValueCode;
    private String accountCode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getAcctBookId() { return acctBookId; }
    public void setAcctBookId(Long acctBookId) { this.acctBookId = acctBookId; }
    public String getRouteDimCode() { return routeDimCode; }
    public void setRouteDimCode(String routeDimCode) { this.routeDimCode = routeDimCode; }
    public String getDimValueCode() { return dimValueCode; }
    public void setDimValueCode(String dimValueCode) { this.dimValueCode = dimValueCode; }
    public String getAccountCode() {
        return accountCode;
    }

    public void setAccountCode(String accountCode) {
        this.accountCode = accountCode;
    }
}
