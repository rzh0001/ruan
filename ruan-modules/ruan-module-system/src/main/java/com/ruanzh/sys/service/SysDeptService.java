package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import java.util.List;

/**
 * 部门表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDeptService extends BaseService<SysDept> {

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<SysDeptTreeVO> getTree();

    /**
     * 根据父部门ID查询子部门列表
     *
     * @param parentId 父部门ID
     * @return 子部门列表
     */
    List<SysDept> listByParentId(UUID parentId);

    /**
     * 检查部门名称在同级是否存在
     *
     * @param deptName 部门名称
     * @param parentId 父部门ID
     * @return 是否存在
     */
    boolean existsByNameAndParentId(String deptName, UUID parentId);

    /**
     * 检查部门名称在同级是否存在（排除指定ID）
     *
     * @param deptName 部门名称
     * @param parentId 父部门ID
     * @param excludeId 排除的部门ID
     * @return 是否存在
     */
    boolean existsByNameAndParentIdExcludeId(String deptName, UUID parentId, UUID excludeId);

    /**
     * 检查部门编码是否存在
     *
     * @param deptCode 部门编码
     * @return 是否存在
     */
    boolean existsByDeptCode(String deptCode);

    /**
     * 获取同级部门的最大编码序号
     *
     * @param parentId 父部门ID
     * @param prefix 编码前缀
     * @return 最大序号
     */
    int getMaxSequenceByParentId(UUID parentId, String prefix);

}