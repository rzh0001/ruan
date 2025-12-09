package com.ruanzh.job.util;

import com.ruanzh.job.entity.JobInfo;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;

/**
 * 定时任务处理（禁止并发执行）
 *
 * @author ruanzh
 */
@DisallowConcurrentExecution
public class QuartzDisallowConcurrentExecution extends AbstractQuartzJob {
    @Override
    protected void doExecute(JobExecutionContext context, JobInfo job) throws Exception {
        JobInvokeUtil.invokeMethod(job);
    }
}
