package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysDataPermission;

import java.util.List;

/**
 * 数据权限表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysDataPermissionMapper extends BaseMapper<SysDataPermission> {

    /**
     * 根据账户ID、数据类型与最低权限类型查询可访问的数据ID列表。
     *
     * @param accountId     账户ID
     * @param dataType      数据类型
     * @param permissionType 最低权限类型：1查看，2编辑，3删除
     * @return 数据ID列表
     */
    @Select("SELECT DISTINCT data_id FROM sys_data_permission WHERE account_id = #{accountId} " +
            "AND data_type = #{dataType} AND permission_type >= #{permissionType} AND status = 1 " +
            "AND deleted = 0 AND (expire_time IS NULL OR expire_time > NOW())")
    List<UUID> selectAccessibleDataIds(@Param("accountId") UUID accountId, @Param("dataType") String dataType,
                                       @Param("permissionType") Integer permissionType);

    /**
     * 检查账户是否对特定数据有指定类型的权限
     * 
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型：1查看，2编辑，3删除
     * @return 权限数量（大于0表示有权限）
     */
    @Select("SELECT COUNT(*) FROM sys_data_permission WHERE account_id = #{accountId} " +
            "AND data_type = #{dataType} AND data_id = #{dataId} " +
            "AND permission_type >= #{permissionType} AND status = 1 " +
            "AND deleted = 0 AND (expire_time IS NULL OR expire_time > NOW())")
    int checkAccountDataPermission(@Param("accountId") UUID accountId, @Param("dataType") String dataType, 
                               @Param("dataId") UUID dataId, @Param("permissionType") Integer permissionType);

}
