package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmBadCase;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmBadCase 映射层（表 {@code PmBadCase} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmBadCaseMapper extends BaseMapper<PmBadCase> {

}
