package com.ruanzh.sys.service;

import com.ruanzh.service.BaseService;
import com.ruanzh.sys.entity.SysAccount;

import java.util.List;
import java.util.Optional;

/**
 * 用户表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysAccountService extends BaseService<SysAccount> {

    // ========== 业务特有方法 ==========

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
     * @return 数据权限范围值
     */
    Integer getUserDataScope(Long userId);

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
     * 重置账户密码
     *
     * @param id 账户ID
     * @param newPassword 新密码
     * @return 操作结果
     */
    boolean resetPassword(Long id, String newPassword);

    /**
     * 修改账户状态
     *
     * @param id 账户ID
     * @param status 状态
     * @return 操作结果
     */
    boolean changeStatus(Long id, Integer status);
}
