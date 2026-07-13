package com.ruanzh.job.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.job.dao.JobInfoMapper;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import com.ruanzh.job.service.JobInfoService;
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

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobInfoServiceImpl extends BaseServiceImpl<JobInfoMapper, JobInfo> implements JobInfoService {

    private final Scheduler scheduler;
    private final TaskFactory taskFactory;

    /**
     * 项目启动时，初始化定时器
     * 主要是防止手动修改数据库导致未同步到定时任务处理（注：不能手动修改数据库ID和任务组名，否则会导致脏数据）
     */
    @Override
    public void init() throws SchedulerException {
        scheduler.clear();
        List<JobInfo> jobList = list();
        log.info("Quartz Init: Found {} jobs in database.", jobList.size());
        for (JobInfo job : jobList) {
            log.info("Quartz Init: Scheduling job {} ({})", job.getJobName(), job.getJobGroup());
            ScheduleUtils.createScheduleJob(scheduler, job);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(@NonNull JobInfo job) {
        // 验证任务配置
        if (!taskFactory.validateTask(job)) {
            throw new BusinessException("任务配置验证失败: " + job.getInvokeTarget());
        }
        
        job.setStatus(0); // 0正常
        boolean result = super.save(job);
        if (result) {
            try {
                ScheduleUtils.createScheduleJob(scheduler, job);
                log.info("成功创建定时任务: {} - {}", job.getJobName(), taskFactory.getTaskDescription(job));
            } catch (SchedulerException e) {
                throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "创建定时任务失败: " + e.getMessage());
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(JobInfo job) {
        // 验证任务配置
        if (!taskFactory.validateTask(job)) {
            throw new BusinessException("任务配置验证失败: " + job.getInvokeTarget());
        }
        
        boolean result = super.updateById(job);
        if (result) {
            try {
                ScheduleUtils.updateScheduleJob(scheduler, job);
                log.info("成功更新定时任务: {} - {}", job.getJobName(), taskFactory.getTaskDescription(job));
            } catch (SchedulerException e) {
                throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "更新定时任务失败: " + e.getMessage());
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(java.io.Serializable id) {
        JobInfo job = getById(id);
        boolean result = super.removeById(id);
        if (result) {
            try {
                ScheduleUtils.deleteScheduleJob(scheduler, job.getId(), job.getJobGroup());
            } catch (SchedulerException e) {
                throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "删除定时任务失败: " + e.getMessage());
            }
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
        ScheduleUtils.run(scheduler, getById(job.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(JobInfo job) throws SchedulerException {
        JobInfo dbJob = getById(job.getId());
        if (dbJob == null) {
            return;
        }
        if (job.getStatus() == 1) { // 1 = pause
            pauseJob(dbJob);
        } else {
            resumeJob(dbJob);
        }
    }
}
