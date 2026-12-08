package com.example.voucher.module.voucher.infrastructure.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 推送所需的凭证头查询行。 */
public class VoucherPushRow {

    private Long id;
    private Long acctBookId;
    private String voucherNo;
    private String voucherWord;
    private LocalDate postingDate;
    private String summary;
    private BigDecimal totalDebit;
    private BigDecimal totalCredit;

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

    public String getVoucherNo() {
        return voucherNo;
    }

    public void setVoucherNo(String voucherNo) {
        this.voucherNo = voucherNo;
    }

    public String getVoucherWord() {
        return voucherWord;
    }

    public void setVoucherWord(String voucherWord) {
        this.voucherWord = voucherWord;
    }

    public LocalDate getPostingDate() {
        return postingDate;
    }

    public void setPostingDate(LocalDate postingDate) {
        this.postingDate = postingDate;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public BigDecimal getTotalDebit() {
        return totalDebit;
    }

    public void setTotalDebit(BigDecimal totalDebit) {
        this.totalDebit = totalDebit;
    }

    public BigDecimal getTotalCredit() {
        return totalCredit;
    }

    public void setTotalCredit(BigDecimal totalCredit) {
        this.totalCredit = totalCredit;
    }
}
