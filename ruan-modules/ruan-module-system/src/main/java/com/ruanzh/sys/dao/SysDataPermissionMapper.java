package com.ruanzh.sys.dao;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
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
     * 根据账户ID和数据类型查询数据权限列表
     * 
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE account_id = #{accountId} AND data_type = #{dataType} " +
            "AND status = 1 ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByAccountIdAndDataType(@Param("accountId") UUID accountId, @Param("dataType") String dataType);

    /**
     * 根据账户ID、数据类型和数据ID查询特定数据权限
     * 
     * @param accountId 账户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 数据权限信息
     */
    @Select("SELECT * FROM sys_data_permission WHERE account_id = #{accountId} AND data_type = #{dataType} " +
            "AND data_id = #{dataId} AND status = 1")
    SysDataPermission selectByAccountAndData(@Param("accountId") UUID accountId, @Param("dataType") String dataType, @Param("dataId") UUID dataId);

    /**
     * 根据数据类型和数据ID查询所有有权限的账户
     * 
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE data_type = #{dataType} AND data_id = #{dataId} " +
            "AND status = 1 ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByDataTypeAndId(@Param("dataType") String dataType, @Param("dataId") UUID dataId);

    /**
     * 根据账户ID查询账户所有有效的数据权限
     * 
     * @param accountId 账户ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE account_id = #{accountId} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "ORDER BY data_type ASC, assigned_time DESC")
    List<SysDataPermission> selectValidByAccountId(@Param("accountId") UUID accountId);

    /**
     * 根据分配人ID查询分配的数据权限列表
     * 
     * @param assignedBy 分配人ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE assigned_by = #{assignedBy} " +
            "ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByAssignedBy(@Param("assignedBy") UUID assignedBy);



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
            "AND (expire_time IS NULL OR expire_time > NOW())")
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
            "AND (expire_time IS NULL OR expire_time > NOW())")
    int checkAccountDataPermission(@Param("accountId") UUID accountId, @Param("dataType") String dataType, 
                               @Param("dataId") UUID dataId, @Param("permissionType") Integer permissionType);

    /**
     * 根据权限类型查询数据权限列表
     * 
     * @param permissionType 权限类型
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE permission_type = #{permissionType} " +
            "AND status = 1 ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByPermissionType(@Param("permissionType") Integer permissionType);

    /**
     * 统计账户的数据权限数量
     * 
     * @param accountId 账户ID
     * @param dataType 数据类型（可选）
     * @return 权限数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_data_permission WHERE account_id = #{accountId} " +
            "AND status = 1 " +
            "<if test='dataType != null and dataType != \"\"'>" +
            "AND data_type = #{dataType}" +
            "</if>" +
            "</script>")
    int countAccountDataPermissions(@Param("accountId") UUID accountId, @Param("dataType") String dataType);

}
