package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysPasswordHistory;

/**
 * 账户密码历史表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysPasswordHistoryMapper extends BaseMapper<SysPasswordHistory> {

}