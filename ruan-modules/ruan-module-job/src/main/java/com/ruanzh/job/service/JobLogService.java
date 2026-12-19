package com.ruanzh.job.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.job.entity.JobLog;

/**
 * 定时任务调度日志表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface JobLogService extends BaseService<JobLog> {

    /**
     * 异步写入一条任务执行日志。
     *
     * <p>与操作审计日志 {@code SysOperationLogService#saveAsync} 同一模式：实现内部兜住全部异常并打印
     * 完整堆栈，绝不影响 Quartz 执行线程。traceId 通过 {@code jobLog.traceId} 携带，异步线程无需依赖
     * 调用线程的 MDC。</p>
     *
     * @param jobLog 任务执行日志（可为 null，内部忽略）
     */
    void saveAsync(JobLog jobLog);

}
