package com.ruanzh.sys.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作审计日志 Mapper。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
