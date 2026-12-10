package com.example.voucher.module.voucher.infrastructure.entity;

/** 事件与凭证号关联查询行。 */
public class VoucherEventNoRow {

    private Long eventId;
    private String voucherNo;

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getVoucherNo() { return voucherNo; }
    public void setVoucherNo(String voucherNo) { this.voucherNo = voucherNo; }
}
