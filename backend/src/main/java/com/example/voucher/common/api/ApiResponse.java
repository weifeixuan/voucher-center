package com.example.voucher.common.api;

/**
 * 接口统一返回结构。所有接口都返回这个结构，字段固定为 code、message、data 三个。
 *
 * @param code    结果码，见 {@link com.example.voucher.common.exception.ErrorCode}，成功时为 OK
 * @param message 说明文字，出错时写明原因
 * @param data    业务数据，出错时为 null
 */
public record ApiResponse<T>(String code, String message, T data) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("OK", "", data);
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
