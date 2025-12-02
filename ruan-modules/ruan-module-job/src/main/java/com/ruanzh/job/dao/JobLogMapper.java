package com.ruanzh.job.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.job.entity.JobLog;

/**
 * 定时任务调度日志表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface JobLogMapper extends BaseMapper<JobLog> {

}
