package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmProjectMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmProjectMember 映射层（表 {@code PmProjectMember} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmProjectMemberMapper extends BaseMapper<PmProjectMember> {

}
