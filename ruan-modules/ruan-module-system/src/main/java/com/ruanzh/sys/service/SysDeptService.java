package com.ruanzh.sys.service;

import com.ruanzh.service.BaseService;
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
     * 获取部门树形结构
     * @return 部门树列表
     */
    List<SysDeptTreeVO> getDeptTree();

    /**
     * 获取指定部门的所有子部门ID（包括子部门的子部门）
     * @param deptId 部门ID
     * @return 子部门ID列表
     */
    List<Long> getChildDeptIds(Long deptId);

    /**
     * 获取指定账户管理的部门ID列表（包括子部门）
     * @param accountId 账户ID
     * @return 管理的部门ID列表
     */
    List<Long> getManagedDeptIds(Long accountId);

}
