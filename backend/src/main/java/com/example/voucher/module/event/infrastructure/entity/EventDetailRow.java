package com.example.voucher.module.event.infrastructure.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 事件详情查询行。 */
public class EventDetailRow extends EventListRow {

    private String docType;
    private String docNo;
    private String amountsJson;
    private String dimsJson;
    private String rawPayload;
    private LocalDateTime updateTime;

    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType; }
    public String getDocNo() { return docNo; }
    public void setDocNo(String docNo) { this.docNo = docNo; }
    public String getAmountsJson() { return amountsJson; }
    public void setAmountsJson(String amountsJson) { this.amountsJson = amountsJson; }
    public String getDimsJson() { return dimsJson; }
    public void setDimsJson(String dimsJson) { this.dimsJson = dimsJson; }
    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
