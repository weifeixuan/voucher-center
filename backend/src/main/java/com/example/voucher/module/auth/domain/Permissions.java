package com.example.voucher.module.auth.domain;

import java.util.Set;

/** 权限点常量。 */
public final class Permissions {

    public static final String PLATFORM_TENANT_MANAGE = "platform:tenant:manage";
    public static final String SYSTEM_USER_VIEW = "system:user:view";
    public static final String SYSTEM_USER_MANAGE = "system:user:manage";
    public static final String SYSTEM_ROLE_VIEW = "system:role:view";
    public static final String SYSTEM_ROLE_MANAGE = "system:role:manage";
    public static final String EVENT_VIEW = "event:view";
    public static final String VOUCHER_VIEW = "voucher:view";
    public static final String BOOK_VIEW = "book:view";
    public static final String BOOK_MANAGE = "book:manage";
    public static final String ACCOUNT_VIEW = "account:view";
    public static final String ACCOUNT_MANAGE = "account:manage";
    public static final String ROUTE_VIEW = "route:view";
    public static final String TEMPLATE_VIEW = "template:view";
    public static final String TEMPLATE_MANAGE = "template:manage";
    public static final String TEMPLATE_PUBLISH = "template:publish";
    public static final String PUSH_VIEW = "push:view";
    public static final String PUSH_RETRY = "push:retry";

    private static final Set<String> TENANT_ASSIGNABLE = Set.of(
            SYSTEM_USER_VIEW, SYSTEM_USER_MANAGE, SYSTEM_ROLE_VIEW, SYSTEM_ROLE_MANAGE,
            EVENT_VIEW, VOUCHER_VIEW, BOOK_VIEW, BOOK_MANAGE, ACCOUNT_VIEW, ACCOUNT_MANAGE,
            ROUTE_VIEW, TEMPLATE_VIEW, TEMPLATE_MANAGE, TEMPLATE_PUBLISH, PUSH_VIEW, PUSH_RETRY);

    private Permissions() {
    }

    public static boolean isTenantAssignable(String code) {
        return TENANT_ASSIGNABLE.contains(code);
    }
}
