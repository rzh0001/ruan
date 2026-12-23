package com.ruanzh.user.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.user.entity.UserApiKey;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_api_key 映射层（用户个人域表，无原生 SQL 注解，查询走 QueryWrapper/BaseMapper）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface UserApiKeyMapper extends BaseMapper<UserApiKey> {
}
