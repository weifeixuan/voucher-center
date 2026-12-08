package com.example.voucher.module.event.domain;

/** 事件侧关心的凭证生成失败原因。 */
public enum VoucherGenerationError {

    AMOUNT_ITEM_MISSING,
    INVALID_AMOUNT,
    UNBALANCED,
    ACCOUNT_NOT_FOUND,
    ROUTE_NOT_FOUND,
    MULTIPLE_BALANCE_RULES
}
