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
 * @author ruanzh
 * @since 1.0
 */
@Component
public class SystemContext {

    private static final ThreadLocal<Boolean> TASK = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> INTERNAL_QUERY = new ThreadLocal<>();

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

    /** 将当前内部标记传递到异步线程；未标记时不改变目标线程行为。 */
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

    /** 清除当前线程全部系统上下文（任务标识与内部查询标记）。 */
    public static void clear() {
        TASK.remove();
        INTERNAL_QUERY.remove();
    }
}
