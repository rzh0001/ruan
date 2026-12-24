package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmTaskCase;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmTaskCase 映射层（表 {@code PmTaskCase} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmTaskCaseMapper extends BaseMapper<PmTaskCase> {

}
