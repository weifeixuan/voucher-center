package com.example.voucher.module.voucher.domain;

/** 平衡校验失败的原因。 */
public enum BalanceError {

    /** 分录少于两条 */
    TOO_FEW_ENTRIES,
    /** 借方合计不等于贷方合计 */
    UNBALANCED,
    /** 分录或金额为空 */
    INVALID_AMOUNT
}
