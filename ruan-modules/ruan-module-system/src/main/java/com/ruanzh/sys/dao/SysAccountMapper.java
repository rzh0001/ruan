package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysAccount;

import java.util.List;

/**
 * 用户表 映射层
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysAccountMapper extends BaseMapper<SysAccount> {

    /**
     * 更新部门负责人标识
     *
     * @param userId 用户ID
     * @param isLeader 是否为负责人
     * @return 更新行数
     */
    @Update("UPDATE sys_account SET is_dept_leader = #{isLeader} WHERE id = #{userId}")
    int updateDeptLeaderFlag(@Param("userId") Long userId, @Param("isLeader") boolean isLeader);

    /**
     * 查询用户管辖的部门ID列表
     *
     * @param userId 用户ID
     * @return 部门ID列表
     */
    @Select("SELECT d.id FROM sys_dept d WHERE d.leader_user_id = #{userId} AND d.status = 1")
    List<Long> selectManagedDeptIds(@Param("userId") Long userId);

    /**
     * 统计部门用户数量
     *
     * @param deptId 部门ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    int countUsersByDeptId(@Param("deptId") Long deptId);
}
