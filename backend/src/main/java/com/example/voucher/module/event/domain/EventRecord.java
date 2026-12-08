package com.example.voucher.module.event.domain;

/** 已持久化事件的最小领域记录。 */
public record EventRecord(long id, EventStatus status, String errorMsg) {
}
