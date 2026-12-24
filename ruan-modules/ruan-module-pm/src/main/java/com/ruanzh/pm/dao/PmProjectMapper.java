package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmProject;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmProject 映射层（表 {@code PmProject} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmProjectMapper extends BaseMapper<PmProject> {

}
