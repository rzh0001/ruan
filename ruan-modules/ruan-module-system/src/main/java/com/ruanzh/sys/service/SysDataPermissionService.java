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
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void assignDataPermission(Long accountId, String dataType, Long dataId, Integer permissionType);



    /**
     * 回收数据权限
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     */
    void revokeDataPermission(Long accountId, String dataType, Long dataId);

    /**
     * 获取账户数据权限列表
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @return 数据权限列表
     */
    List<SysDataPermission> getAccountDataPermissions(Long accountId, String dataType);

    /**
     * 批量分配权限
     *
     * @param accountIds 账户ID列表
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型
     */
    void batchAssignPermission(List<Long> accountIds, String dataType, Long dataId, Integer permissionType);



    /**
     * 检查账户是否有数据权限
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 是否有权限
     */
    boolean hasDataPermission(Long accountId, String dataType, Long dataId);

    /**
     * 获取账户可访问的数据ID列表
     *
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @return 数据ID列表
     */
    List<Long> getAccessibleDataIds(Long accountId, String dataType);



    /**
     * 获取权限分配历史
     *
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 权限分配历史
     */
    List<SysDataPermission> getPermissionHistory(String dataType, Long dataId);

    /**
     * 清理账户所有数据权限
     *
     * @param accountId 账户ID
     */
    void clearAccountDataPermissions(Long accountId);
}
