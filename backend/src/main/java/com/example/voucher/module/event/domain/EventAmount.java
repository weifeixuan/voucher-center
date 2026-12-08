package com.example.voucher.module.event.domain;

import java.math.BigDecimal;

/** 事件携带的金额项。 */
public record EventAmount(String item, BigDecimal amount) {
}
