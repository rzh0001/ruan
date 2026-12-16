package com.ruanzh.job.task;

import com.ruanzh.job.util.AbstractQuartzJob;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.springframework.stereotype.Component;

/**
 * 示例定时任务：只在日志中输出任务信息，由基类统一写入 job_log。
 * 使用 @DisallowConcurrentExecution 演示“禁止并发执行”的正确配置方式：
 * 创建任务时 JobInfo.concurrent 应传 1，与注解保持一致。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component("sampleLogTask")
@DisallowConcurrentExecution
public class SampleLogTask extends AbstractQuartzJob {

    /** 日志关键字，便于本地验证任务是否真正执行。 */
    public static final String LOG_MARKER = "[SampleLogTask]";

    @Override
    protected void execute() {
        log.info("{} 示例任务执行成功，时间: {}", LOG_MARKER, java.time.LocalDateTime.now());
    }

    @Override
    protected String getTaskName() {
        return "示例日志任务";
    }

    @Override
    protected void beforeExecute() {
        log.info("{} 开始执行示例任务", LOG_MARKER);
    }

    @Override
    protected void afterExecute() {
        log.info("{} 示例任务执行结束", LOG_MARKER);
    }
}
