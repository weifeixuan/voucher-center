package com.example.voucher.module.voucher.domain;

import java.math.BigDecimal;

/**
 * 金额解析的上下文。
 *
 * @param input       事件与金额项
 * @param totalDebit  当前借方合计
 * @param totalCredit 当前贷方合计
 */
public record AmountContext(EntryCalculationInput input, BigDecimal totalDebit, BigDecimal totalCredit) {
}
