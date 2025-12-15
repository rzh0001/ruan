package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.enums.DataScopeEnum;

import java.util.List;
import java.util.Optional;

/**
 * 用户表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysAccountService extends IService<SysAccount> {

    Optional<SysAccount> findByLoginName(String loginName);

    Optional<SysAccount> findByEmail(String email);

    Optional<SysAccount> findByActivationToken(String token);

    void blockAccount(Long id);

    /**
     * 为用户分配角色
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     */
    void assignRoles(Long userId, List<Long> roleIds);

    /**
     * 获取用户角色ID列表
     *
     * @param userId 用户ID
     * @return 角色ID列表
     */
    List<Long> getUserRoleIds(Long userId);

    /**
     * 获取用户数据权限范围
     *
     * @param userId 用户ID
     * @return 数据权限范围
     */
    DataScopeEnum getUserDataScope(Long userId);

    /**
     * 获取用户可访问的部门ID列表
     *
     * @param userId 用户ID
     * @return 部门ID列表
     */
    List<Long> getUserAccessibleDeptIds(Long userId);

    /**
     * 检查用户是否为部门主管
     *
     * @param userId 用户ID
     * @return 是否为部门主管
     */
    boolean isDeptLeader(Long userId);

    /**
     * 获取用户详细信息（包含部门、职位信息）
     *
     * @param userId 用户ID
     * @return 用户详细信息
     */
    SysAccount getUserDetailInfo(Long userId);

    /**
     * 根据部门路径获取用户列表
     *
     * @param deptPath 部门路径
     * @return 用户列表
     */
    List<SysAccount> getUsersByDeptPath(String deptPath);

    /**
     * 获取所有部门主管
     *
     * @return 部门主管列表
     */
    List<SysAccount> getDeptLeaders();

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     */
    void clearUserPermissionCache(Long userId);

    /**
     * 获取带数据权限过滤的用户列表
     *
     * @return 用户列表
     */
    List<SysAccount> getAccountsWithDataScope();

    /**
     * 带数据权限的用户搜索
     *
     * @param keyword 搜索关键词
     * @return 用户列表
     */
    List<SysAccount> searchAccountsByKeyword(String keyword);
}
