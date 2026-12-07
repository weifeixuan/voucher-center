package com.example.voucher.module.push.infrastructure.client;

/**
 * 一次推送的结果。无论下游是哪个平台，推送流程只认识这个结构。
 *
 * @param success      是否推送成功
 * @param voucherNo    下游返回的凭证号，失败时为 null
 * @param voucherId    下游返回的凭证标识，失败时为 null
 * @param errorCode    失败时的错误码
 * @param errorMessage 失败时的错误说明
 */
public record PushResult(boolean success, String voucherNo, String voucherId,
                         String errorCode, String errorMessage) {

    public static PushResult ok(String voucherNo, String voucherId) {
        return new PushResult(true, voucherNo, voucherId, null, null);
    }

    public static PushResult fail(String errorCode, String errorMessage) {
        return new PushResult(false, null, null, errorCode, errorMessage);
    }
}
