package com.example.voucher.module.voucher.domain;

import java.math.BigDecimal;

/**
 * 事件携带的一个金额项。
 *
 * @param code   金额项编码
 * @param amount 金额
 */
public record AmountItem(String code, BigDecimal amount) {
}
