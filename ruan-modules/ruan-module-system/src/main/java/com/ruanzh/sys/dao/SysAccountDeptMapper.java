package com.ruanzh.sys.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysAccountDept;
import org.apache.ibatis.annotations.Mapper;

/**
 * 账户-部门关联表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysAccountDeptMapper extends BaseMapper<SysAccountDept> {
}
