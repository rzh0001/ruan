package com.ruanzh.job.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.job.entity.JobInfo;

/**
 * 定时任务调度表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface JobInfoMapper extends BaseMapper<JobInfo> {

}
