package com.ruanzh.dev.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.dev.entity.DevTableConfig;

/**
 * 开发工具表配置表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface DevTableConfigMapper extends BaseMapper<DevTableConfig> {

}
