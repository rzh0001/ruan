package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysLoginLog;

/**
 * 登录日志表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {

}
