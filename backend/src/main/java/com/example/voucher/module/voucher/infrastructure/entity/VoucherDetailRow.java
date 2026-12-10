package com.example.voucher.module.voucher.infrastructure.entity;

import java.time.LocalDateTime;

/** 凭证详情查询行。 */
public class VoucherDetailRow extends VoucherListRow {

    private Long eventId;
    private Long templateId;
    private String sourceType;
    private String maker;
    private LocalDateTime updateTime;

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getMaker() { return maker; }
    public void setMaker(String maker) { this.maker = maker; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
