package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysDept;
import java.util.List;

/**
 * 部门表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {

    /**
     * 根据父部门ID查询子部门列表
     * 
     * @param parentId 父部门ID
     * @return 子部门列表
     */
    @Select("SELECT * FROM sys_dept WHERE parent_id = #{parentId} AND status = 1 ORDER BY sort_order ASC")
    List<SysDept> selectChildrenByParentId(@Param("parentId") Long parentId);

    /**
     * 查询所有部门，按层级和排序字段排序
     * 
     * @return 部门列表
     */
    @Select("SELECT * FROM sys_dept WHERE status = 1 ORDER BY dept_level ASC, sort_order ASC")
    List<SysDept> selectAllOrderByLevel();

    /**
     * 根据部门路径查询所有下级部门
     * 
     * @param deptPath 部门路径
     * @return 下级部门列表
     */
    @Select("SELECT * FROM sys_dept WHERE dept_path LIKE CONCAT(#{deptPath}, '%') AND status = 1 ORDER BY dept_level ASC")
    List<SysDept> selectChildrenByPath(@Param("deptPath") String deptPath);

    /**
     * 根据部门ID列表查询部门信息
     * 
     * @param deptIds 部门ID列表
     * @return 部门列表
     */
    List<SysDept> selectByDeptIds(@Param("deptIds") List<Long> deptIds);

    /**
     * 查询指定部门的所有上级部门
     * 
     * @param deptPath 部门路径
     * @return 上级部门列表
     */
    List<SysDept> selectParentsByPath(@Param("deptPath") String deptPath);

    /**
     * 根据主管账户ID查询管理的部门列表
     * 
     * @param leaderAccountId 主管账户ID
     * @return 部门列表
     */
    @Select("SELECT * FROM sys_dept WHERE leader_account_id = #{leaderAccountId} AND status = 1")
    List<SysDept> selectByLeaderAccountId(@Param("leaderAccountId") Long leaderAccountId);

    /**
     * 检查部门下是否有子部门
     * 
     * @param deptId 部门ID
     * @return 子部门数量
     */
    @Select("SELECT COUNT(*) FROM sys_dept WHERE parent_id = #{deptId} AND status = 1")
    int countChildrenByDeptId(@Param("deptId") Long deptId);

    /**
     * 检查部门下是否有用户
     * 
     * @param deptId 部门ID
     * @return 用户数量
     */
    @Select("SELECT COUNT(*) FROM sys_account WHERE dept_id = #{deptId} AND status = 1")
    int countUsersByDeptId(@Param("deptId") Long deptId);

    /**
     * 更新部门路径信息
     * 
     * @param deptId 部门ID
     * @param deptPath 新的部门路径
     * @param deptLevel 新的部门层级
     * @return 更新行数
     */
    @Update("UPDATE sys_dept SET dept_path = #{deptPath}, dept_level = #{deptLevel} WHERE id = #{deptId}")
    int updateDeptPathAndLevel(@Param("deptId") Long deptId, @Param("deptPath") String deptPath, @Param("deptLevel") Integer deptLevel);

    /**
     * 批量更新子部门的路径信息
     * 
     * @param oldPath 旧路径前缀
     * @param newPath 新路径前缀
     * @return 更新行数
     */
    @Update("UPDATE sys_dept SET dept_path = REPLACE(dept_path, #{oldPath}, #{newPath}), " +
            "dept_level = dept_level + #{levelDiff} " +
            "WHERE dept_path LIKE CONCAT(#{oldPath}, '%') AND id != #{excludeId}")
    int updateChildrenPath(@Param("oldPath") String oldPath, @Param("newPath") String newPath, 
                          @Param("levelDiff") Integer levelDiff, @Param("excludeId") Long excludeId);

    /**
     * 批量更新子部门的路径信息
     *
     * @param oldPath 旧路径前缀
     * @param newPath 新路径前缀
     * @param levelDiff 层级差异
     * @param excludeId 排除的部门ID
     * @return 更新行数
     */
    @Update("UPDATE sys_dept SET dept_path = REPLACE(dept_path, #{oldPath}, #{newPath}), " +
            "dept_level = dept_level + #{levelDiff} " +
            "WHERE dept_path LIKE CONCAT(#{oldPath}, '%') AND id != #{excludeId}")
    int batchUpdateChildrenPath(@Param("oldPath") String oldPath, @Param("newPath") String newPath, 
                               @Param("levelDiff") int levelDiff, @Param("excludeId") Long excludeId);

}
