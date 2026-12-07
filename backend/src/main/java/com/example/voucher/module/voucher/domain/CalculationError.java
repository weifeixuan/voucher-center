package com.example.voucher.module.voucher.domain;

/** 分录计算失败的原因。 */
public enum CalculationError {

    AMOUNT_ITEM_MISSING,
    INVALID_AMOUNT,
    ACCOUNT_NOT_FOUND,
    ROUTE_NOT_FOUND,
    MULTIPLE_BALANCE_RULES,
    UNSUPPORTED_SOURCE
}
