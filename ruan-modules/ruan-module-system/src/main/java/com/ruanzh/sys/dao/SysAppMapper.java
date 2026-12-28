package com.ruanzh.sys.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysApp;
import org.apache.ibatis.annotations.Mapper;

/**
 * 应用元数据映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysAppMapper extends BaseMapper<SysApp> {
}
