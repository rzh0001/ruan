package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmTaskState;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmTaskState 映射层（表 {@code PmTaskState} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmTaskStateMapper extends BaseMapper<PmTaskState> {

}
