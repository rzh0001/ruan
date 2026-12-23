package com.ruanzh.sys.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysApiKey;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_api_key 映射层（全局认证基建表，无原生 SQL 注解，查询走 QueryWrapper/BaseMapper）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysApiKeyMapper extends BaseMapper<SysApiKey> {
}
