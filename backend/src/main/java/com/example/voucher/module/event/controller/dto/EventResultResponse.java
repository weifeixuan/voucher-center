package com.example.voucher.module.event.controller.dto;

/** 事件处理结果，推送和查询共用。 */
public record EventResultResponse(String sourceSystem, String sourceEventNo, String status,
                                  String voucherNo, String errorMsg) {
}
