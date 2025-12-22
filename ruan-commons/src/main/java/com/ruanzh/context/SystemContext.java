package com.ruanzh.context;

import org.springframework.stereotype.Component;

/**
 * 系统上下文
 * 用于在定时任务等非Web环境下传递上下文信息
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class SystemContext {

    private static final ThreadLocal<Boolean> TASK = new ThreadLocal<>();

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
     *
     * @return 是否为任务环境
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
