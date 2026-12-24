package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmTask 映射层（表 {@code PmTask} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmTaskMapper extends BaseMapper<PmTask> {

}
