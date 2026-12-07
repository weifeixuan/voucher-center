package com.example.voucher.module.voucher.domain;

/**
 * 平衡校验结果。
 *
 * @param balanced 是否平衡
 * @param error    不平衡时的原因
 */
public record BalanceResult(boolean balanced, BalanceError error) {

    public BalanceResult {
        if (balanced && error != null) {
            throw new IllegalArgumentException("平衡时不能带错误原因");
        }
        if (!balanced && error == null) {
            throw new IllegalArgumentException("不平衡时必须带错误原因");
        }
    }

    public static BalanceResult ok() {
        return new BalanceResult(true, null);
    }

    public static BalanceResult fail(BalanceError error) {
        return new BalanceResult(false, error);
    }
}
