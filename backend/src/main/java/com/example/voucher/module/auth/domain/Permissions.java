package com.example.voucher.module.auth.domain;

/** 权限点常量。 */
public final class Permissions {

    public static final String PLATFORM_TENANT_MANAGE = "platform:tenant:manage";
    public static final String SYSTEM_USER_MANAGE = "system:user:manage";
    public static final String SYSTEM_ROLE_MANAGE = "system:role:manage";
    public static final String BOOK_MANAGE = "book:manage";
    public static final String ACCOUNT_MANAGE = "account:manage";
    public static final String TEMPLATE_MANAGE = "template:manage";
    public static final String TEMPLATE_PUBLISH = "template:publish";
    public static final String PUSH_VIEW = "push:view";
    public static final String PUSH_RETRY = "push:retry";

    private Permissions() {
    }
}
