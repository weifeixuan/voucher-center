package com.example.voucher.common.context;

import java.util.function.Supplier;

/**
 * 租户上下文。保存“当前这次操作属于哪个租户、是哪个用户做的”。
 *
 * <p>请求进入时由认证环节设置；之后所有数据访问都从这里取租户，不从请求参数里取，
 * 所以用户无法通过修改参数访问其他租户的数据。
 *
 * <p>上下文保存在当前线程里，请求结束时必须调用 {@link #clear()}。
 */
public final class TenantContext {

    private static final ThreadLocal<Holder> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static boolean hasContext() {
        return HOLDER.get() != null;
    }

    private record Holder(Long tenantId, Long userId, boolean skipTenant) {
    }

    /** 设置当前操作的租户和用户 */
    public static void set(Long tenantId, Long userId) {
        HOLDER.set(new Holder(tenantId, userId, false));
    }

    /** 清空租户上下文后执行一段不需要租户条件的登录或初始化操作 */
    public static <T> T runWithoutTenantAndContext(Supplier<T> action) {
        Holder origin = HOLDER.get();
        HOLDER.remove();
        try {
            return action.get();
        } finally {
            HOLDER.set(origin);
        }
    }

    /**
     * 在不追加租户条件的情况下执行一段操作，用于平台管理员查看跨租户数据、
     * 定时任务跨租户领取推送任务。只有明确需要跨租户的代码才能调用。
     */
    public static <T> T runWithoutTenant(Supplier<T> action) {
        Holder origin = HOLDER.get();
        HOLDER.set(new Holder(origin == null ? null : origin.tenantId(), origin == null ? null : origin.userId(), true));
        try {
            return action.get();
        } finally {
            HOLDER.set(origin);
        }
    }

    /** 当前租户编号；平台管理员等不属于租户的情况为 null */
    public static Long getTenantId() {
        Holder holder = HOLDER.get();
        return holder == null ? null : holder.tenantId();
    }

    /** 当前用户编号 */
    public static Long getUserId() {
        Holder holder = HOLDER.get();
        return holder == null ? null : holder.userId();
    }

    /** 当前操作是否声明了跳过租户条件 */
    public static boolean isSkipTenant() {
        Holder holder = HOLDER.get();
        return holder != null && holder.skipTenant();
    }

    /** 清理上下文。请求结束或任务结束时必须调用，避免影响线程池里的下一个请求 */
    public static void clear() {
        HOLDER.remove();
    }
}
