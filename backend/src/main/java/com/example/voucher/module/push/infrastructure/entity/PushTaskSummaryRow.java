package com.example.voucher.module.push.infrastructure.entity;

import java.time.LocalDateTime;

/** 按凭证汇总的推送状态。 */
public class PushTaskSummaryRow {

    private Long voucherId;
    private String status;
    private Integer attemptCount;
    private String extVoucherNo;
    private String errorMsg;
    private LocalDateTime pushTime;

    public Long getVoucherId() { return voucherId; }
    public void setVoucherId(Long voucherId) { this.voucherId = voucherId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
    public String getExtVoucherNo() { return extVoucherNo; }
    public void setExtVoucherNo(String extVoucherNo) { this.extVoucherNo = extVoucherNo; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public LocalDateTime getPushTime() { return pushTime; }
    public void setPushTime(LocalDateTime pushTime) { this.pushTime = pushTime; }
}
