package com.ruanzh.context;

/**
 * 系统上下文
 * 用于在定时任务等非Web环境下传递上下文信息
 *
 * @author ruanzh
 * @since 1.0
 */
public class SystemContext {

    private static final ThreadLocal<Boolean> TASK = new ThreadLocal<>();

    /**
     * 设置用户ID
     *
     */
    public static void setTask(Boolean task) {
        TASK.set(task);
    }

    /**
     * 获取用户ID
     *
     * @return 用户ID
     */
    public static Boolean isTask() {
        return Boolean.TRUE.equals(TASK.get());
    }

    /**
     * 清除上下文
     */
    public static void clear() {
        TASK.remove();
    }
}
