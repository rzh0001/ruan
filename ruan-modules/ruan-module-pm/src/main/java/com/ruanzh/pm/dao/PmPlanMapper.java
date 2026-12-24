package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmPlan;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmPlan 映射层（表 {@code PmPlan} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmPlanMapper extends BaseMapper<PmPlan> {

}
