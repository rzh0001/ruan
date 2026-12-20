package com.ruanzh.job.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.job.dao.JobInfoMapper;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.validation.CronExpressionValidator;
import com.ruanzh.job.util.ScheduleUtils;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobInfoServiceImpl extends BaseServiceImpl<JobInfoMapper, JobInfo> implements JobInfoService {

    private static final CronExpressionValidator CRON_EXPRESSION_VALIDATOR = new CronExpressionValidator();

    private final Scheduler scheduler;
    private final TaskFactory taskFactory;

    /**
     * Quartz 变更无法参与数据库事务：有事务时放到 afterCommit，避免 DB 回滚后调度器仍残留任务；
     * 无事务（如单元测试）时立即执行，保持原有调用语义。
     */
    private void runAfterCommit(SchedulerAction action, String failureMessage) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        action.run();
                    } catch (Exception e) {
                        // 已提交无法回滚，只能记录并告警，由运维/补偿任务修正。
                        log.error("{}: {}", failureMessage, e.getMessage(), e);
                    }
                }
            });
        } else {
            try {
                action.run();
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR.getCode(),
                        failureMessage + e.getMessage());
            }
        }
    }

    @FunctionalInterface
    private interface SchedulerAction {
        void run() throws Exception;
    }

    /**
     * 项目启动时，初始化定时器
     * 主要是防止手动修改数据库导致未同步到定时任务处理（注：不能手动修改数据库ID和任务组名，否则会导致脏数据）
     * <p>
     * 注意：不能调用 scheduler.clear()。JDBC 集群模式下多个实例共享 QRTZ_ 表，
     * 任一实例启动清库都会删掉其他实例已注册的任务，滚动发布时会造成任务丢失/重复触发。
     * ScheduleUtils.createScheduleJob 内部按 JobKey 做 checkExists → deleteJob → scheduleJob，
     * 即幂等 upsert：存在则重建（reschedule），不存在则新建，多实例可安全重复执行。
     * </p>
     */
    @Override
    public void init() throws SchedulerException {
        List<JobInfo> jobList = list();
        log.info("Quartz Init: Found {} jobs in database.", jobList.size());
        for (JobInfo job : jobList) {
            try {
                // 启动时只读取数据库，不修改存量脏数据；单条校验或调度失败只告警跳过，避免中止整个应用启动。
                if (!isValidCronExpression(job.getCronExpression())) {
                    log.warn("Quartz Init: 跳过非法 cron 任务，任务 id={}, name={}, cron={}",
                            job.getId(), job.getJobName(), job.getCronExpression());
                    continue;
                }
                log.info("Quartz Init: Scheduling job {} ({})", job.getJobName(), job.getJobGroup());
                ScheduleUtils.createScheduleJob(scheduler, job);
            } catch (Exception e) {
                log.warn("Quartz Init: 跳过调度失败任务，任务 id={}, name={}, cron={}, invokeTarget={}",
                        job.getId(), job.getJobName(), job.getCronExpression(), job.getInvokeTarget(), e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(@NonNull JobInfo job) {
        validateCronExpression(job);
        // 验证任务配置
        if (!taskFactory.validateTask(job)) {
            throw new BusinessException("任务配置验证失败: " + job.getInvokeTarget());
        }
        
        job.setStatus(0); // 0正常
        boolean result = super.save(job);
        if (result) {
            JobInfo saved = job;
            runAfterCommit(() -> {
                ScheduleUtils.createScheduleJob(scheduler, saved);
                log.info("成功创建定时任务: {} - {}", saved.getJobName(), taskFactory.getTaskDescription(saved));
            }, "创建定时任务失败: ");
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(JobInfo job) {
        validateCronExpression(job);
        // 验证任务配置
        if (!taskFactory.validateTask(job)) {
            throw new BusinessException("任务配置验证失败: " + job.getInvokeTarget());
        }
        
        boolean result = super.updateById(job);
        if (result) {
            JobInfo updated = job;
            runAfterCommit(() -> {
                ScheduleUtils.updateScheduleJob(scheduler, updated);
                log.info("成功更新定时任务: {} - {}", updated.getJobName(), taskFactory.getTaskDescription(updated));
            }, "更新定时任务失败: ");
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(java.io.Serializable id) {
        JobInfo job = getById(id);
        if (job == null) {
            throw new BusinessException("定时任务不存在，无法删除，ID: " + id);
        }
        boolean result = super.removeById(id);
        if (result) {
            runAfterCommit(() -> ScheduleUtils.deleteScheduleJob(scheduler, job.getId(), job.getJobGroup()),
                    "删除定时任务失败: ");
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pauseJob(JobInfo job) throws SchedulerException {
        job.setStatus(1); // 1暂停
        if (super.updateById(job)) {
            ScheduleUtils.pauseJob(scheduler, job.getId(), job.getJobGroup());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resumeJob(JobInfo job) throws SchedulerException {
        job.setStatus(0); // 0正常
        if (super.updateById(job)) {
            ScheduleUtils.resumeJob(scheduler, job.getId(), job.getJobGroup());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(JobInfo job) throws SchedulerException {
        JobInfo dbJob = job == null || job.getId() == null ? null : getById(job.getId());
        if (dbJob == null) {
            throw new BusinessException("定时任务不存在，无法执行");
        }
        ScheduleUtils.run(scheduler, dbJob);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(JobInfo job) throws SchedulerException {
        JobInfo dbJob = getById(job.getId());
        if (dbJob == null) {
            return;
        }
        // 不能直接调用 pauseJob/resumeJob：它们是同类上的 @Transactional 方法，
        // this.xxx() 自调用会绕过 Spring 事务代理。当前方法已开启事务，
        // 直接落库 + 调度器操作即在同一事务语义内完成。
        int targetStatus = Integer.valueOf(1).equals(job.getStatus()) ? 1 : 0; // 1=暂停 0=正常
        dbJob.setStatus(targetStatus);
        if (super.updateById(dbJob)) {
            if (targetStatus == 1) {
                ScheduleUtils.pauseJob(scheduler, dbJob.getId(), dbJob.getJobGroup());
            } else {
                ScheduleUtils.resumeJob(scheduler, dbJob.getId(), dbJob.getJobGroup());
            }
        }
    }

    /** 在触发调度器前统一校验 cron，避免 Quartz 抛出的运行时异常被包装成 500。 */
    private void validateCronExpression(JobInfo job) {
        String expression = job.getCronExpression();
        if (expression == null || expression.isBlank()) {
            throw new BusinessException("Cron 表达式不能为空");
        }
        if (!isValidCronExpression(expression)) {
            throw new BusinessException("Cron 表达式格式非法，应为 Quartz 6/7 位：秒 分 时 日 月 周 [年]");
        }
    }

    private boolean isValidCronExpression(String expression) {
        return CRON_EXPRESSION_VALIDATOR.isValid(expression, null);
    }
}
