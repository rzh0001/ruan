package com.ruanzh.job.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.dao.JobLogMapper;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.web.domain.Result;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 定时任务调度日志表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class JobLogServiceImpl extends BaseServiceImpl<JobLogMapper, JobLog>  implements JobLogService{

    /**
     * 异步落库。必须 catch 全部异常并打印完整堆栈：任务日志是旁路记录，写入失败不能影响任务执行结果，
     * 也不能被 @Async 吞成无声失败。
     *
     * <p>traceId 已由调用方写入 {@code jobLog.traceId}（Quartz 执行线程的 MDC），这里只把它扩展回
     * 异步线程 MDC，便于日志排查时仍能按同一 traceId 关联，不依赖调用线程的 MDC 生命周期。</p>
     */
    @Async
    @Override
    public void saveAsync(JobLog jobLog) {
        if (jobLog == null) {
            return;
        }
        String traceId = jobLog.getTraceId();
        boolean mdcSet = false;
        try {
            if (traceId != null && !traceId.isBlank() && MDC.get(Result.TRACE_ID_KEY) == null) {
                MDC.put(Result.TRACE_ID_KEY, traceId);
                mdcSet = true;
            }
            save(jobLog);
        } catch (Throwable t) {
            log.error("异步保存任务执行日志失败: jobName={}, traceId={}",
                    jobLog.getJobName(), traceId, t);
        } finally {
            if (mdcSet) {
                MDC.remove(Result.TRACE_ID_KEY);
            }
        }
    }

}
