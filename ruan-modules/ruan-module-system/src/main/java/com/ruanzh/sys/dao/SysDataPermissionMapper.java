package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysDataPermission;
import java.time.LocalDateTime;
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
     * 根据用户ID和数据类型查询数据权限列表
     * 
     * @param userId 用户ID
     * @param dataType 数据类型
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE user_id = #{userId} AND data_type = #{dataType} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByUserIdAndDataType(@Param("userId") Long userId, @Param("dataType") String dataType);

    /**
     * 根据用户ID、数据类型和数据ID查询特定数据权限
     * 
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 数据权限信息
     */
    @Select("SELECT * FROM sys_data_permission WHERE user_id = #{userId} AND data_type = #{dataType} " +
            "AND data_id = #{dataId} AND status = 1 AND (expire_time IS NULL OR expire_time > NOW())")
    SysDataPermission selectByUserAndData(@Param("userId") Long userId, @Param("dataType") String dataType, @Param("dataId") Long dataId);

    /**
     * 根据数据类型和数据ID查询所有有权限的用户
     * 
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE data_type = #{dataType} AND data_id = #{dataId} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByDataTypeAndId(@Param("dataType") String dataType, @Param("dataId") Long dataId);

    /**
     * 根据用户ID查询用户所有有效的数据权限
     * 
     * @param userId 用户ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE user_id = #{userId} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "ORDER BY data_type ASC, assigned_time DESC")
    List<SysDataPermission> selectValidByUserId(@Param("userId") Long userId);

    /**
     * 根据分配人ID查询分配的数据权限列表
     * 
     * @param assignedBy 分配人ID
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE assigned_by = #{assignedBy} " +
            "ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByAssignedBy(@Param("assignedBy") Long assignedBy);

    /**
     * 查询即将过期的数据权限（指定天数内过期）
     * 
     * @param days 天数
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE status = 1 " +
            "AND expire_time IS NOT NULL " +
            "AND expire_time > NOW() " +
            "AND expire_time <= DATE_ADD(NOW(), INTERVAL #{days} DAY) " +
            "ORDER BY expire_time ASC")
    List<SysDataPermission> selectExpiringSoon(@Param("days") int days);

    /**
     * 查询已过期但状态仍为有效的数据权限
     * 
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE status = 1 " +
            "AND expire_time IS NOT NULL AND expire_time <= NOW()")
    List<SysDataPermission> selectExpiredButActive();

    /**
     * 批量更新过期权限状态
     * 
     * @return 更新行数
     */
    @Update("UPDATE sys_data_permission SET status = 0 " +
            "WHERE status = 1 AND expire_time IS NOT NULL AND expire_time <= NOW()")
    int updateExpiredPermissions();

    /**
     * 根据用户ID和数据类型查询可访问的数据ID列表
     * 
     * @param userId 用户ID
     * @param dataType 数据类型
     * @return 数据ID列表
     */
    @Select("SELECT DISTINCT data_id FROM sys_data_permission WHERE user_id = #{userId} " +
            "AND data_type = #{dataType} AND status = 1 " +
            "AND (expire_time IS NULL OR expire_time > NOW())")
    List<Long> selectAccessibleDataIds(@Param("userId") Long userId, @Param("dataType") String dataType);

    /**
     * 检查用户是否对特定数据有指定类型的权限
     * 
     * @param userId 用户ID
     * @param dataType 数据类型
     * @param dataId 数据ID
     * @param permissionType 权限类型：1查看，2编辑，3删除
     * @return 权限数量（大于0表示有权限）
     */
    @Select("SELECT COUNT(*) FROM sys_data_permission WHERE user_id = #{userId} " +
            "AND data_type = #{dataType} AND data_id = #{dataId} " +
            "AND permission_type >= #{permissionType} AND status = 1 " +
            "AND (expire_time IS NULL OR expire_time > NOW())")
    int checkUserDataPermission(@Param("userId") Long userId, @Param("dataType") String dataType, 
                               @Param("dataId") Long dataId, @Param("permissionType") Integer permissionType);

    /**
     * 根据权限类型查询数据权限列表
     * 
     * @param permissionType 权限类型
     * @return 数据权限列表
     */
    @Select("SELECT * FROM sys_data_permission WHERE permission_type = #{permissionType} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "ORDER BY assigned_time DESC")
    List<SysDataPermission> selectByPermissionType(@Param("permissionType") Integer permissionType);

    /**
     * 统计用户的数据权限数量
     * 
     * @param userId 用户ID
     * @param dataType 数据类型（可选）
     * @return 权限数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_data_permission WHERE user_id = #{userId} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > NOW()) " +
            "<if test='dataType != null and dataType != \"\"'>" +
            "AND data_type = #{dataType}" +
            "</if>" +
            "</script>")
    int countUserDataPermissions(@Param("userId") Long userId, @Param("dataType") String dataType);

}
