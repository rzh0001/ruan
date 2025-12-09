package com.ruanzh.job.util;

import com.ruanzh.job.entity.JobInfo;
import org.quartz.JobExecutionContext;

/**
 * 定时任务处理（允许并发执行）
 *
 * @author ruanzh
 */
public class QuartzJobExecution extends AbstractQuartzJob {
    @Override
    protected void doExecute(JobExecutionContext context, JobInfo job) throws Exception {
        JobInvokeUtil.invokeMethod(job);
    }
}
