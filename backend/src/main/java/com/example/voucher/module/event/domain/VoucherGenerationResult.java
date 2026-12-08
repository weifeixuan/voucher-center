package com.example.voucher.module.event.domain;

/** 凭证生成端口的结果。 */
public record VoucherGenerationResult(
        boolean success,
        Long voucherId,
        String voucherNo,
        VoucherGenerationError error) {

    public static VoucherGenerationResult success(long voucherId, String voucherNo) {
        return new VoucherGenerationResult(true, voucherId, voucherNo, null);
    }

    public static VoucherGenerationResult failure(VoucherGenerationError error) {
        return new VoucherGenerationResult(false, null, null, error);
    }
}
