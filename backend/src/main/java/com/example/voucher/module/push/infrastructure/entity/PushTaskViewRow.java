package com.example.voucher.module.push.infrastructure.entity;

import java.time.LocalDateTime;

/** 推送任务监控查询行。 */
public class PushTaskViewRow {

    private Long id;
    private Long voucherId;
    private String voucherNo;
    private String bookCode;
    private String status;
    private Integer attemptCount;
    private LocalDateTime nextRetryTime;
    private String extVoucherNo;
    private String extVoucherId;
    private String errorCode;
    private String errorMsg;
    private LocalDateTime lastAttemptTime;
    private LocalDateTime pushTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Long voucherId) {
        this.voucherId = voucherId;
    }

    public String getVoucherNo() {
        return voucherNo;
    }

    public void setVoucherNo(String voucherNo) {
        this.voucherNo = voucherNo;
    }

    public String getBookCode() {
        return bookCode;
    }

    public void setBookCode(String bookCode) {
        this.bookCode = bookCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(Integer attemptCount) {
        this.attemptCount = attemptCount;
    }

    public LocalDateTime getNextRetryTime() {
        return nextRetryTime;
    }

    public void setNextRetryTime(LocalDateTime nextRetryTime) {
        this.nextRetryTime = nextRetryTime;
    }

    public String getExtVoucherNo() {
        return extVoucherNo;
    }

    public void setExtVoucherNo(String extVoucherNo) {
        this.extVoucherNo = extVoucherNo;
    }

    public String getExtVoucherId() {
        return extVoucherId;
    }

    public void setExtVoucherId(String extVoucherId) {
        this.extVoucherId = extVoucherId;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public LocalDateTime getLastAttemptTime() {
        return lastAttemptTime;
    }

    public void setLastAttemptTime(LocalDateTime lastAttemptTime) {
        this.lastAttemptTime = lastAttemptTime;
    }

    public LocalDateTime getPushTime() {
        return pushTime;
    }

    public void setPushTime(LocalDateTime pushTime) {
        this.pushTime = pushTime;
    }
}
