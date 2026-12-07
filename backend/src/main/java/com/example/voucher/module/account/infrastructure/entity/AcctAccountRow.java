package com.example.voucher.module.account.infrastructure.entity;

/** acct_account 查询行。 */
public class AcctAccountRow {

    private String accountCode;
    private String accountName;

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
}
