package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysDept;

import java.util.List;

/**
 * 部门表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDeptService extends IService<SysDept> {

    /**
     * 获取部门树形结构
     *
     * @return 部门树列表
     */
    List<SysDept> getDeptTree();

    /**
     * 根据父部门ID获取子部门列表
     *
     * @param parentId 父部门ID
     * @return 子部门列表
     */
    List<SysDept> getChildrenByParentId(Long parentId);

    /**
     * 根据部门路径获取所有下级部门
     *
     * @param deptPath 部门路径
     * @return 下级部门列表
     */
    List<SysDept> getChildrenByPath(String deptPath);

    /**
     * 计算并更新部门层级信息
     *
     * @param dept 部门信息
     */
    void calculateDeptHierarchy(SysDept dept);

    /**
     * 设置部门主管
     *
     * @param deptId 部门ID
     * @param leaderUserId 主管用户ID
     */
    void setDeptLeader(Long deptId, Long leaderUserId);

    /**
     * 获取用户管辖的部门ID列表
     *
     * @param userId 用户ID
     * @return 部门ID列表
     */
    List<Long> getManagedDeptIds(Long userId);

    /**
     * 验证部门是否可以删除
     *
     * @param deptId 部门ID
     * @return 是否可以删除
     */
    boolean canDelete(Long deptId);

    /**
     * 删除部门（包含安全检查）
     *
     * @param deptId 部门ID
     */
    void deleteDeptSafely(Long deptId);

    /**
     * 更新部门层级关系
     *
     * @param deptId 部门ID
     * @param newParentId 新父部门ID
     */
    void updateDeptHierarchy(Long deptId, Long newParentId);
}
