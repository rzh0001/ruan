package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysRole;
import java.util.List;

/**
 * 用户表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface AccountMapper extends BaseMapper<SysAccount> {

    /**
     * 根据部门ID查询部门用户列表
     * 
     * @param deptId 部门ID
     * @return 用户列表
     */
    @Select("SELECT * FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    List<SysAccount> selectByDeptId(@Param("deptId") Long deptId);

    /**
     * 根据部门ID列表查询用户列表
     * 
     * @param deptIds 部门ID列表
     * @return 用户列表
     */
    List<SysAccount> selectByDeptIds(@Param("deptIds") List<Long> deptIds);

    /**
     * 根据账户ID查询账户详细信息（包含部门和职位信息）
     * 
     * @param accountId 账户ID
     * @return 账户信息
     */
    @Select("SELECT a.*, d.dept_name, d.dept_code, p.position_name " +
            "FROM sys_account a " +
            "LEFT JOIN sys_dept d ON a.dept_id = d.id " +
            "LEFT JOIN sys_position p ON a.position_id = p.id " +
            "WHERE a.id = #{accountId} AND a.status = 1")
    SysAccount selectUserWithDeptAndPosition(@Param("accountId") Long accountId);

    /**
     * 根据登录名查询用户（用于登录验证）
     * 
     * @param loginName 登录名
     * @return 用户信息
     */
    @Select("SELECT * FROM sys_account WHERE login_name = #{loginName} AND status = 1")
    SysAccount selectByLoginName(@Param("loginName") String loginName);

    /**
     * 根据邮箱查询用户
     * 
     * @param email 邮箱
     * @return 用户信息
     */
    @Select("SELECT * FROM sys_account WHERE email = #{email} AND status = 1")
    SysAccount selectByEmail(@Param("email") String email);

    /**
     * 查询部门主管列表
     * 
     * @return 部门主管账户列表
     */
    @Select("SELECT a.* FROM sys_account a " +
            "INNER JOIN sys_dept d ON a.id = d.leader_account_id " +
            "WHERE a.status = 1 AND d.status = 1")
    List<SysAccount> selectDeptLeaders();

    /**
     * 根据角色ID查询拥有该角色的用户列表
     * 
     * @param roleId 角色ID
     * @return 用户列表
     */
    @Select("SELECT a.* FROM sys_account a " +
            "INNER JOIN sys_account_role ar ON a.id = ar.account_id " +
            "WHERE ar.role_id = #{roleId} AND a.status = 1")
    List<SysAccount> selectByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询账户管辖的部门ID列表（如果是部门主管）
     * 
     * @param accountId 账户ID
     * @return 部门ID列表
     */
    @Select("SELECT d.id FROM sys_dept d WHERE d.leader_account_id = #{accountId} AND d.status = 1")
    List<Long> selectManagedDeptIds(@Param("accountId") Long accountId);

    /**
     * 查询账户管辖的所有下级部门ID列表（递归查询）
     * 
     * @param accountId 账户ID
     * @return 部门ID列表
     */
    List<Long> selectAllManagedDeptIds(@Param("accountId") Long accountId);

    /**
     * 更新账户最后登录时间
     * 
     * @param accountId 账户ID
     * @param loginTime 登录时间
     * @return 更新行数
     */
    @Update("UPDATE sys_account SET last_login_time = #{loginTime} WHERE id = #{accountId}")
    int updateLastLoginTime(@Param("accountId") Long accountId, @Param("loginTime") java.time.LocalDateTime loginTime);

    /**
     * 根据职位ID查询用户列表
     * 
     * @param positionId 职位ID
     * @return 用户列表
     */
    @Select("SELECT * FROM sys_account WHERE position_id = #{positionId} AND status = 1")
    List<SysAccount> selectByPositionId(@Param("positionId") Long positionId);

    /**
     * 查询指定部门及其下级部门的所有用户
     * 
     * @param deptPath 部门路径
     * @return 用户列表
     */
    @Select("SELECT a.* FROM sys_account a " +
            "INNER JOIN sys_dept d ON a.dept_id = d.id " +
            "WHERE d.dept_path LIKE CONCAT(#{deptPath}, '%') AND a.status = 1 AND d.status = 1")
    List<SysAccount> selectByDeptPath(@Param("deptPath") String deptPath);

    /**
     * 统计部门用户数量
     * 
     * @param deptId 部门ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    int countByDeptId(@Param("deptId") Long deptId);

    /**
     * 检查登录名是否已存在
     * 
     * @param loginName 登录名
     * @param excludeId 排除的用户ID（用于更新时检查）
     * @return 用户数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_account WHERE login_name = #{loginName} " +
            "<if test='excludeId != null'>" +
            "AND id != #{excludeId}" +
            "</if>" +
            "</script>")
    int checkLoginNameExists(@Param("loginName") String loginName, @Param("excludeId") Long excludeId);

    /**
     * 检查邮箱是否已存在
     * 
     * @param email 邮箱
     * @param excludeId 排除的用户ID（用于更新时检查）
     * @return 用户数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_account WHERE email = #{email} " +
            "<if test='excludeId != null'>" +
            "AND id != #{excludeId}" +
            "</if>" +
            "</script>")
    int checkEmailExists(@Param("email") String email, @Param("excludeId") Long excludeId);

    /**
     * 查询所有部门ID列表
     *
     * @return 部门ID列表
     */
    @Select("SELECT DISTINCT dept_id FROM sys_account WHERE dept_id IS NOT NULL AND status = 1")
    List<Long> selectAllDeptIds();

    /**
     * 查询部门及其子部门的ID列表
     *
     * @param deptId 部门ID
     * @return 部门ID列表
     */
    @Select("SELECT d.id FROM sys_dept d WHERE d.id = #{deptId} OR d.parent_id = #{deptId} AND d.status = 1")
    List<Long> selectDeptAndChildIds(@Param("deptId") Long deptId);

    /**
     * 查询账户详细信息
     *
     * @param accountId 账户ID
     * @return 账户详细信息
     */
    @Select("SELECT a.*, d.dept_name, d.dept_code, p.position_name " +
            "FROM sys_account a " +
            "LEFT JOIN sys_dept d ON a.dept_id = d.id " +
            "LEFT JOIN sys_position p ON a.position_id = p.id " +
            "WHERE a.id = #{accountId}")
    SysAccount selectUserDetailInfo(@Param("accountId") Long accountId);

    /**
     * 统计部门用户数量
     *
     * @param deptId 部门ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    int countUsersByDeptId(@Param("deptId") Long deptId);

    /**
     * 更新部门负责人标识
     *
     * @param userId 用户ID
     * @param isLeader 是否为负责人
     * @return 更新行数
     */
    @Update("UPDATE sys_account SET is_dept_leader = #{isLeader} WHERE id = #{userId}")
    int updateDeptLeaderFlag(@Param("userId") Long userId, @Param("isLeader") boolean isLeader);

}
