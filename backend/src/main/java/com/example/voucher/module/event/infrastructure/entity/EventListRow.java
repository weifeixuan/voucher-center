package com.example.voucher.module.event.infrastructure.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 事件列表查询行。 */
public class EventListRow {

    private Long id;
    private String sourceSystem;
    private String sourceEventNo;
    private String bizModelCode;
    private String eventTypeCode;
    private String bookCode;
    private LocalDate bizDate;
    private String status;
    private Long matchedTemplateId;
    private String errorMsg;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }
    public String getSourceEventNo() { return sourceEventNo; }
    public void setSourceEventNo(String sourceEventNo) { this.sourceEventNo = sourceEventNo; }
    public String getBizModelCode() { return bizModelCode; }
    public void setBizModelCode(String bizModelCode) { this.bizModelCode = bizModelCode; }
    public String getEventTypeCode() { return eventTypeCode; }
    public void setEventTypeCode(String eventTypeCode) { this.eventTypeCode = eventTypeCode; }
    public String getBookCode() { return bookCode; }
    public void setBookCode(String bookCode) { this.bookCode = bookCode; }
    public LocalDate getBizDate() { return bizDate; }
    public void setBizDate(LocalDate bizDate) { this.bizDate = bizDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getMatchedTemplateId() { return matchedTemplateId; }
    public void setMatchedTemplateId(Long matchedTemplateId) { this.matchedTemplateId = matchedTemplateId; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
