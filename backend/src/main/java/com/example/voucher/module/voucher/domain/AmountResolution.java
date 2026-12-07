package com.example.voucher.module.voucher.domain;

import java.math.BigDecimal;

/**
 * 金额解析结果。
 *
 * @param amount 解析出的金额
 * @param error  失败原因
 */
public record AmountResolution(BigDecimal amount, CalculationError error) {

    public static AmountResolution ok(BigDecimal amount) {
        return new AmountResolution(amount, null);
    }

    public static AmountResolution fail(CalculationError error) {
        return new AmountResolution(null, error);
    }
}
