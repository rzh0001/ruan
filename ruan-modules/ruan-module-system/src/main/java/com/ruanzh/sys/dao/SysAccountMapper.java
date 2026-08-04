package com.ruanzh.sys.dao;
import java.util.UUID;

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
     * @param accountId 账户ID
     * @param isLeader 是否为负责人
     * @return 更新行数
     */
    @Update("UPDATE sys_account SET is_dept_leader = #{isLeader} WHERE id = #{accountId}")
    int updateDeptLeaderFlag(@Param("accountId") UUID accountId, @Param("isLeader") boolean isLeader);

    /**
     * 查询账户管辖的部门ID列表
     *
     * @param accountId 账户ID
     * @return 部门ID列表
     */
    @Select("SELECT d.id FROM sys_dept d WHERE d.leader_account_id = #{accountId} AND d.status = 1")
    List<UUID> selectManagedDeptIds(@Param("accountId") UUID accountId);

    /**
     * 统计部门用户数量
     *
     * @param deptId 部门ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    int countUsersByDeptId(@Param("deptId") UUID deptId);

    /**
     * 更新用户密码和状态
     *
     * @param loginName 登录名
     * @param password 加密后的密码
     * @param status 状态
     * @return 更新行数
     */
    @Update("UPDATE sys_account SET password = #{password}, status = #{status} WHERE login_name = #{loginName}")
    int updatePasswordAndStatus(@Param("loginName") String loginName, @Param("password") String password, @Param("status") Integer status);
}
