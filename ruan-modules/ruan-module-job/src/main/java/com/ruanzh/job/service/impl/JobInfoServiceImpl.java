package com.ruanzh.job.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.dao.JobInfoMapper;
import com.ruanzh.job.service.JobInfoService;
import org.springframework.stereotype.Service;

/**
 * 定时任务调度表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class JobInfoServiceImpl extends ServiceImpl<JobInfoMapper, JobInfo>  implements JobInfoService{

}
