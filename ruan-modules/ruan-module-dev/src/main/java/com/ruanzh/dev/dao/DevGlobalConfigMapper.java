package com.ruanzh.dev.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.dev.entity.DevGlobalConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 开发工具全局配置表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface DevGlobalConfigMapper extends BaseMapper<DevGlobalConfig> {

}