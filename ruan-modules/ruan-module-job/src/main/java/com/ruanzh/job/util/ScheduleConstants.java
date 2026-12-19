package com.ruanzh.job.util;

import lombok.Getter;

/**
 * 任务调度通用常量
 *
 * @author ruanzh
 */
public class ScheduleConstants {
    public static final String TASK_CLASS_NAME = "TASK_CLASS_NAME";

    /** 执行目标key */
    public static final String TASK_PROPERTIES = "TASK_PROPERTIES";
    public static final String TASK_ID = "TASK_ID";

    // ---- 任务元数据随 Quartz JobDataMap 持久化：执行时无需再查 job_info（消除每次执行 1 次 getById） ----
    /** 任务名称快照 */
    public static final String JOB_NAME = "JOB_NAME";
    /** 任务组名快照 */
    public static final String JOB_GROUP = "JOB_GROUP";
    /** 调用目标快照 */
    public static final String INVOKE_TARGET = "INVOKE_TARGET";
    /** 任务参数快照 */
    public static final String JOB_PARAMS = "JOB_PARAMS";

    /** 默认 */
    public static final int MISFIRE_DEFAULT = 0;

    /** 忽略错过执行 */
    public static final int MISFIRE_IGNORE_MISFIRES = 1;

    /** 触发一次执行 */
    public static final int MISFIRE_FIRE_AND_PROCEED = 2;

    /** 不触发立即执行 */
    public static final int MISFIRE_DO_NOTHING = 3;

    @Getter
    public enum Status {
        /**
         * 正常
         */
        NORMAL(0),
        /**
         * 暂停
         */
        PAUSE(1);

        private final int value;

        Status(int value) {
            this.value = value;
        }

    }
}
