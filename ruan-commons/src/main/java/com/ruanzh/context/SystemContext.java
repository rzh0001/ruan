package com.ruanzh.context;

import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 系统上下文
 * <p>用于在定时任务、启动初始化、已授权的公开查询等非 Web 用户会话场景下显式声明
 * 「这是系统内部查询」。数据权限方言对未登录查询默认注入 {@code 1 = 0}，
 * 只有带此标记的内部查询才放行；标记必须由入口代码显式设置，绝不根据「没有登录态」自动推断。</p>
 * <p>同一标记对<strong>已登录</strong>路径同样生效（直接跳过行级数据权限注入）：用于认证/注册等
 * 必须在登录态下仍能跨行读取的内部流程，以及删除主表时清理关联行的内部副作用
 * （否则非超管只能清掉操作者权限范围内的关联行）。标记只在 {@code runAsInternal}/{@code callAsInternal}
 * 的作用域内有效，结束后恢复原值。</p>
 *
 * <p><b>认证上下文（{@code AUTH_CONTEXT}，与内部查询标记独立）</b>：API Key 认证入口
 * （{@code ApiKeyInterceptor}）与登录收尾（{@code AuthServiceImpl.finishLogin} 的 DB 段）
 * 用 {@link #callAsAuthentication(Supplier)}/{@link #runAsAuthentication(Runnable)} 声明
 * 「这是认证期的身份查询」。它比内部查询标记<strong>更收窄</strong>：方言只放行
 * {@code AUTH_METADATA_TABLES} 白名单表（查 key、查账号、加载角色/权限/部门），
 * 白名单之外的业务表仍逐表注入 {@code 1 = 0}，绝不像内部查询那样整查询放行。
 * 标记不继承子线程、不随 {@link #propagate(Runnable)} 传播，作用域结束（含异常）恢复原值。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class SystemContext {

    private static final ThreadLocal<Boolean> TASK = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> INTERNAL_QUERY = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> AUTH_CONTEXT = new ThreadLocal<>();

    /**
     * 设置任务标识
     *
     * @param task 是否为任务环境
     */
    public static void setTask(Boolean task) {
        TASK.set(task);
    }

    /**
     * 判断是否为任务环境
     */
    public static Boolean isTask() {
        return Boolean.TRUE.equals(TASK.get());
    }

    /**
     * 是否允许绕过行级数据权限：任务环境或显式标记的内部查询。
     */
    public static boolean isInternalQuery() {
        return isTask() || Boolean.TRUE.equals(INTERNAL_QUERY.get());
    }

    /**
     * 是否处于认证上下文：认证入口正在为该请求做「身份查询」（查 key/账号、加载登录账户）。
     *
     * <p>仅 {@link #callAsAuthentication(Supplier)}/{@link #runAsAuthentication(Runnable)}
     * 作用域内为 true；与内部查询标记独立，不继承子线程。</p>
     */
    public static boolean isAuthentication() {
        return Boolean.TRUE.equals(AUTH_CONTEXT.get());
    }

    /** 在当前线程以「内部查询」身份执行，结束后恢复原标记（支持嵌套）。 */
    public static void runAsInternal(Runnable action) {
        Boolean previous = INTERNAL_QUERY.get();
        INTERNAL_QUERY.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            if (previous == null) {
                INTERNAL_QUERY.remove();
            } else {
                INTERNAL_QUERY.set(previous);
            }
        }
    }

    /** 在当前线程以「内部查询」身份执行并返回结果，结束后恢复原标记（支持嵌套）。 */
    public static <T> T callAsInternal(Supplier<T> action) {
        Boolean previous = INTERNAL_QUERY.get();
        INTERNAL_QUERY.set(Boolean.TRUE);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                INTERNAL_QUERY.remove();
            } else {
                INTERNAL_QUERY.set(previous);
            }
        }
    }

    /**
     * 在当前线程以「认证上下文」身份执行，结束后恢复原标记（支持嵌套与异常恢复）。
     *
     * <p>只能由认证入口（{@code ApiKeyInterceptor}、{@code AuthServiceImpl.finishLogin} 的 DB 段）调用；
     * 方言在该上下文中只放行 {@code AUTH_METADATA_TABLES} 白名单，业务表仍注入 {@code 1 = 0}。</p>
     */
    public static void runAsAuthentication(Runnable action) {
        Boolean previous = AUTH_CONTEXT.get();
        AUTH_CONTEXT.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            if (previous == null) {
                AUTH_CONTEXT.remove();
            } else {
                AUTH_CONTEXT.set(previous);
            }
        }
    }

    /**
     * 在当前线程以「认证上下文」身份执行并返回结果，结束后恢复原标记（支持嵌套与异常恢复）。
     *
     * <p>只能由认证入口调用；作用域必须只包住身份查询/加载（查 key、查账号、buildLoginAccount、
     * 写 sys_account 等 DB 段），会话建立与事件发布放到上下文外，缩小特权窗口。</p>
     */
    public static <T> T callAsAuthentication(Supplier<T> action) {
        Boolean previous = AUTH_CONTEXT.get();
        AUTH_CONTEXT.set(Boolean.TRUE);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                AUTH_CONTEXT.remove();
            } else {
                AUTH_CONTEXT.set(previous);
            }
        }
    }

    /** 将当前内部标记传递到异步线程；未标记时不改变目标线程行为。认证上下文不随此传播。 */
    public static Runnable propagate(Runnable task) {
        boolean internal = isInternalQuery();
        return () -> {
            if (internal) {
                runAsInternal(task);
            } else {
                task.run();
            }
        };
    }

    /** 清除当前线程全部系统上下文（任务标识、内部查询标记与认证上下文）。 */
    public static void clear() {
        TASK.remove();
        INTERNAL_QUERY.remove();
        AUTH_CONTEXT.remove();
    }
}
