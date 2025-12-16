package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.*;
import com.ruanzh.sys.entity.vo.SysAccountVO;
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

    /**
     * 分页查询系统账户（带条件）
     *
     * @param page 分页对象
     * @param loginName 登录名
     * @param nickname 昵称
     * @param email 邮箱
     * @param status 状态
     * @param deptId 部门ID
     * @return 分页结果
     */
    com.mybatisflex.core.paginate.Page<SysAccount> pageWithConditions(
            com.mybatisflex.core.paginate.Page<SysAccount> page,
            String loginName, String nickname, String email, Integer status, Long deptId);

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

    /**
     * 获取账户的角色ID列表
     *
     * @param id 账户ID
     * @return 角色ID列表
     */
    List<Long> getAccountRoleIds(Long id);

    // ========== 新增的Controller支持方法 ==========

    /**
     * 分页查询账户列表
     *
     * @param queryDto 查询参数
     * @return 分页账户列表
     */
    Page<SysAccountVO> getAccountList(SysAccountQueryDto queryDto);

    /**
     * 根据ID获取账户详情
     *
     * @param id 账户ID
     * @return 账户详情
     */
    SysAccountVO getAccountById(Long id);

    /**
     * 创建新账户
     *
     * @param createDto 账户创建参数
     * @return 创建的账户信息
     */
    SysAccountVO createAccount(SysAccountCreateDto createDto);

    /**
     * 更新账户信息
     *
     * @param updateDto 账户更新参数
     * @return 更新后的账户信息
     */
    SysAccountVO updateAccount(SysAccountUpdateDto updateDto);

    /**
     * 删除账户
     *
     * @param id 账户ID
     * @return 删除成功标识
     */
    boolean deleteAccount(Long id);

    /**
     * 批量删除账户
     *
     * @param ids 账户ID列表
     * @return 删除成功标识
     */
    boolean batchDeleteAccount(List<Long> ids);

    /**
     * 启用/禁用账户
     *
     * @param id 账户ID
     * @param status 状态：1-启用 0-禁用
     * @return 操作成功标识
     */
    boolean changeAccountStatus(Long id, Integer status);

    /**
     * 获取账户的角色列表
     *
     * @param id 账户ID
     * @return 角色ID列表
     */
    List<Long> getAccountRoles(Long id);

    /**
     * 分配账户角色
     *
     * @param id 账户ID
     * @param roleIds 角色ID列表
     * @return 分配成功标识
     */
    boolean assignAccountRoles(Long id, List<Long> roleIds);
}
