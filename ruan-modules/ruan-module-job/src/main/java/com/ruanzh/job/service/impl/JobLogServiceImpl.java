package com.ruanzh.job.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.dao.JobLogMapper;
import com.ruanzh.job.service.JobLogService;
import org.springframework.stereotype.Service;

/**
 * 定时任务调度日志表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class JobLogServiceImpl extends BaseServiceImpl<JobLogMapper, JobLog>  implements JobLogService{

}
