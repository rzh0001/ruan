package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysDataPermission;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据权限表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDataPermissionService extends IService<SysDataPermission> {

    /**
     * 分配数据权限
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void assignDataPermission(Long userId, String dataType, Long dataId, Integer permissionType);

    /**
     * 分配数据权限（带过期时间）
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     * @param expireTime 过期时间
     */
    void assignDataPermission(Long userId, String dataType, Long dataId, Integer permissionType, LocalDateTime expireTime);

    /**
     * 回收数据权限
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     */
    void revokeDataPermission(Long userId, String dataType, Long dataId);

    /**
     * 获取用户数据权限列表
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @return 数据权限列表
     */
    List<SysDataPermission> getUserDataPermissions(Long userId, String dataType);

    /**
     * 批量分配权限
     *
     * @param userIds 用户ID列表
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void batchAssignPermission(List<Long> userIds, String dataType, Long dataId, Integer permissionType);

    /**
     * 批量分配权限（带过期时间）
     *
     * @param userIds 用户ID列表
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     * @param expireTime 过期时间
     */
    void batchAssignPermission(List<Long> userIds, String dataType, Long dataId, Integer permissionType, LocalDateTime expireTime);

    /**
     * 检查用户是否有数据权限
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 是否有权限
     */
    boolean hasDataPermission(Long userId, String dataType, Long dataId);

    /**
     * 获取用户可访问的数据ID列表
     *
     * @param userId 用户ID
     * @param dataType 数据类型
     * @return 数据ID列表
     */
    List<Long> getAccessibleDataIds(Long userId, String dataType);

    /**
     * 自动回收过期权限
     */
    void autoRevokeExpiredPermissions();

    /**
     * 获取权限分配历史
     *
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 权限分配历史
     */
    List<SysDataPermission> getPermissionHistory(String dataType, Long dataId);

    /**
     * 清理用户所有数据权限
     *
     * @param userId 用户ID
     */
    void clearUserDataPermissions(Long userId);
}
