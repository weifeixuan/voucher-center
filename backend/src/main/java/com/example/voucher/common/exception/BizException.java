package com.example.voucher.common.exception;

/**
 * 业务异常。代码里发现不符合业务规则的情况时抛出，由统一异常处理转成接口响应。
 *
 * <p>只用于“可以预期、需要告诉调用方”的问题。程序缺陷直接抛普通运行时异常，按系统错误处理。
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    /** 只用结果码自带的说明 */
    public BizException(ErrorCode errorCode) {
        this(errorCode, errorCode.code());
    }

    /** 带具体说明，例如“账套 A01 不存在” */
    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
