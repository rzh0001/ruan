package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysAccountRole;

import java.util.List;

/**
 * 用户角色关联表 映射层
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysAccountRoleMapper extends BaseMapper<SysAccountRole> {

    /**
     * 根据账户ID删除账户角色关联
     *
     * @param accountId 账户ID
     * @return 删除数量
     */
    @Delete("DELETE FROM sys_account_role WHERE account_id = #{accountId}")
    int deleteByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据账户ID查询角色ID列表
     *
     * @param accountId 账户ID
     * @return 角色ID列表
     */
    @Select("SELECT role_id FROM sys_account_role WHERE account_id = #{accountId}")
    List<UUID> selectRoleIdsByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据角色ID统计用户数量
     *
     * @param roleId 角色ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account_role WHERE role_id = #{roleId}")
    int countUsersByRoleId(@Param("roleId") UUID roleId);

    /**
     * 根据角色ID查询用户ID列表
     *
     * @param roleId 角色ID
     * @return 用户ID列表
     */
    @Select("SELECT account_id FROM sys_account_role WHERE role_id = #{roleId}")
    List<UUID> selectAccountIdsByRoleId(@Param("roleId") UUID roleId);
}
