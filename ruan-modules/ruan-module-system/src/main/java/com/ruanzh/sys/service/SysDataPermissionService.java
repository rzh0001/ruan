package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysDataPermission;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据权限表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDataPermissionService extends BaseService<SysDataPermission> {

    /**
     * 分配数据权限
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void assignDataPermission(UUID accountId, String dataType, UUID dataId, Integer permissionType);



    /**
     * 回收数据权限
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     */
    void revokeDataPermission(UUID accountId, String dataType, UUID dataId);

    /**
     * 获取账户数据权限列表
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @return 数据权限列表
     */
    List<SysDataPermission> getAccountDataPermissions(UUID accountId, String dataType);

    /**
     * 批量分配权限
     *
     * @param accountIds 账户ID列表
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void batchAssignPermission(List<UUID> accountIds, String dataType, UUID dataId, Integer permissionType);



    /**
     * 检查账户是否有数据权限
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 是否有权限
     */
    boolean hasDataPermission(UUID accountId, String dataType, UUID dataId);

    /**
     * 获取账户可访问的数据ID列表
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @return 数据ID列表（等价于 permissionType=1）
     */
    List<UUID> getAccessibleDataIds(UUID accountId, String dataType);

    /**
     * 获取账户可访问的数据ID列表（带最低权限类型过滤）。
     *
     * @param accountId     账户ID
     * @param dataType      数据类型
     * @param permissionType 最低权限类型：1查看，2编辑，3删除
     * @return 数据ID列表
     */
    List<UUID> getAccessibleDataIds(UUID accountId, String dataType, Integer permissionType);



    /**
     * 获取权限分配历史
     *
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 权限分配历史
     */
    List<SysDataPermission> getPermissionHistory(String dataType, UUID dataId);

    /**
     * 清理账户所有数据权限
     *
     * @param accountId 账户ID
     */
    void clearAccountDataPermissions(UUID accountId);
}
