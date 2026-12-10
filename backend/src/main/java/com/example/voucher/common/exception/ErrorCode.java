package com.example.voucher.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 结果码。接口返回的 code 字段和 HTTP 状态码都从这里取。
 *
 * <p>从 OK 到 EVENT_NOT_FOUND 是《上游推送接口契约》定义的结果码，取值不能随意改动。
 */
public enum ErrorCode {

    OK(HttpStatus.OK, "OK"),
    PARAM_INVALID(HttpStatus.BAD_REQUEST, "PARAM_INVALID"),
    TENANT_NOT_FOUND(HttpStatus.BAD_REQUEST, "TENANT_NOT_FOUND"),
    TENANT_DISABLED(HttpStatus.FORBIDDEN, "TENANT_DISABLED"),
    BOOK_NOT_FOUND(HttpStatus.BAD_REQUEST, "BOOK_NOT_FOUND"),
    REF_EVENT_NOT_FOUND(HttpStatus.BAD_REQUEST, "REF_EVENT_NOT_FOUND"),
    REF_EVENT_REVERSED(HttpStatus.BAD_REQUEST, "REF_EVENT_REVERSED"),
    SYSTEM_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "SYSTEM_ERROR"),
    EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "NOT_FOUND"),
    CONFLICT(HttpStatus.CONFLICT, "CONFLICT"),
    INVALID_STATE(HttpStatus.CONFLICT, "INVALID_STATE"),
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND"),
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "ROUTE_NOT_FOUND"),
    ROUTE_EXISTS(HttpStatus.CONFLICT, "ROUTE_EXISTS"),
    TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "TEMPLATE_NOT_FOUND"),
    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "ROLE_NOT_FOUND"),
    ROLE_CODE_EXISTS(HttpStatus.CONFLICT, "ROLE_CODE_EXISTS"),
    USERNAME_EXISTS(HttpStatus.CONFLICT, "USERNAME_EXISTS"),
    TENANT_CODE_EXISTS(HttpStatus.CONFLICT, "TENANT_CODE_EXISTS"),
    BOOK_CODE_EXISTS(HttpStatus.CONFLICT, "BOOK_CODE_EXISTS"),
    ACCOUNT_CODE_EXISTS(HttpStatus.CONFLICT, "ACCOUNT_CODE_EXISTS"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS"),
    ACCOUNT_LOCKED(HttpStatus.UNAUTHORIZED, "ACCOUNT_LOCKED"),

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN"),
    PLATFORM_NOT_SUPPORTED(HttpStatus.INTERNAL_SERVER_ERROR, "PLATFORM_NOT_SUPPORTED"),
    /** 访问带租户字段的表时，当前线程没有设置租户，也没有声明跳过租户条件 */
    TENANT_CONTEXT_MISSING(HttpStatus.INTERNAL_SERVER_ERROR, "TENANT_CONTEXT_MISSING");

    private final HttpStatus httpStatus;
    private final String code;

    ErrorCode(HttpStatus httpStatus, String code) {
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }

    public String code() {
        return code;
    }
}
