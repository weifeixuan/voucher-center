package com.example.voucher.module.voucher.domain;

import com.example.voucher.common.enums.EntrySide;

import java.math.BigDecimal;

/**
 * 平衡校验用到的一行分录，只包含方向和金额。
 *
 * @param side   借贷方向
 * @param amount 金额；红字分录为负数
 */
public record BalanceLine(EntrySide side, BigDecimal amount) {
}
