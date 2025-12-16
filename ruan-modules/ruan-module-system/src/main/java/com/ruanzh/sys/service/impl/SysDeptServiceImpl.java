package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 部门表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements SysDeptService {

    private final SysDeptMapper sysDeptMapper;
    private final SysAccountMapper sysAccountMapper;

    @Override
    public List<SysDept> getDeptTree() {
        List<SysDept> allDepts = sysDeptMapper.selectAllOrderByLevel();
        List<SysDeptTreeVO> treeList = buildDeptTree(allDepts, null);
        // 转换为SysDept列表返回
        return new ArrayList<>(treeList);
    }

    @Override
    public List<SysDept> getChildrenByParentId(Long parentId) {
        return sysDeptMapper.selectChildrenByParentId(parentId);
    }

    @Override
    public List<SysDept> getChildrenByPath(String deptPath) {
        return sysDeptMapper.selectChildrenByPath(deptPath);
    }

    @Override
    @Transactional
    public void calculateDeptHierarchy(SysDept dept) {
        if (dept.getParentId() == null || dept.getParentId() == 0) {
            // 根部门
            dept.setDeptLevel(1);
            dept.setDeptPath("/" + dept.getId() + "/");
        } else {
            // 获取父部门信息
            SysDept parentDept = getById(dept.getParentId());
            if (parentDept == null) {
                throw new BusinessException("父部门不存在");
            }
            
            dept.setDeptLevel(parentDept.getDeptLevel() + 1);
            dept.setDeptPath(parentDept.getDeptPath() + dept.getId() + "/");
        }
    }

    @Override
    @Transactional
    public void setDeptLeader(Long deptId, Long leaderUserId) {
        SysDept dept = getById(deptId);
        if (dept == null) {
            throw new BusinessException("部门不存在");
        }

        // 更新部门主管
        dept.setLeaderAccountId(leaderUserId);
        updateById(dept);

        // 更新用户的部门主管标记
        if (leaderUserId != null) {
            sysAccountMapper.updateDeptLeaderFlag(leaderUserId, true);
        }
    }

    @Override
    public List<Long> getManagedDeptIds(Long userId) {
        return sysAccountMapper.selectManagedDeptIds(userId);
    }

    @Override
    public boolean canDelete(Long deptId) {
        // 检查是否有子部门
        int childCount = sysDeptMapper.countChildrenByDeptId(deptId);
        if (childCount > 0) {
            return false;
        }

        // 检查是否有用户
        int userCount = sysAccountMapper.countUsersByDeptId(deptId);
        return userCount == 0;
    }

    @Override
    @Transactional
    public void deleteDeptSafely(Long deptId) {
        if (!canDelete(deptId)) {
            throw new BusinessException("部门下存在子部门或用户，无法删除");
        }

        removeById(deptId);
    }

    @Override
    @Transactional
    public void updateDeptHierarchy(Long deptId, Long newParentId) {
        SysDept dept = getById(deptId);
        if (dept == null) {
            throw new BusinessException("部门不存在");
        }

        String oldPath = dept.getDeptPath();
        Integer oldLevel = dept.getDeptLevel();

        // 更新当前部门的层级信息
        dept.setParentId(newParentId);
        calculateDeptHierarchy(dept);
        updateById(dept);

        // 计算层级差异
        int levelDiff = dept.getDeptLevel() - oldLevel;
        String newPath = dept.getDeptPath();

        // 批量更新所有子部门的层级信息
        sysDeptMapper.batchUpdateChildrenPath(oldPath, newPath, levelDiff, deptId);
    }

    @Override
    @Transactional
    public boolean save(SysDept entity) {
        // 计算部门层级信息
        calculateDeptHierarchy(entity);
        return super.save(entity);
    }

    @Override
    @Transactional
    public boolean updateById(SysDept entity) {
        SysDept oldDept = getById(entity.getId());
        if (oldDept == null) {
            throw new BusinessException("部门不存在");
        }

        // 如果父部门发生变化，需要重新计算层级
        if (!oldDept.getParentId().equals(entity.getParentId())) {
            updateDeptHierarchy(entity.getId(), entity.getParentId());
        }

        return super.updateById(entity);
    }

    /**
     * 构建部门树形结构
     *
     * @param allDepts 所有部门列表
     * @param parentId 父部门ID
     * @return 部门树列表
     */
    private List<SysDeptTreeVO> buildDeptTree(List<SysDept> allDepts, Long parentId) {
        List<SysDeptTreeVO> result = new ArrayList<>();
        
        // 按父部门ID分组
        Map<Long, List<SysDept>> deptMap = allDepts.stream()
                .collect(Collectors.groupingBy(dept -> 
                    dept.getParentId() == null ? 0L : dept.getParentId()));

        // 获取指定父部门下的子部门
        List<SysDept> children = deptMap.get(parentId == null ? 0L : parentId);
        if (children != null) {
            for (SysDept dept : children) {
                // 创建树形VO对象
                SysDeptTreeVO treeVO = new SysDeptTreeVO();
                BeanUtils.copyProperties(dept, treeVO);
                
                // 递归构建子部门树
                List<SysDeptTreeVO> subChildren = buildDeptTree(allDepts, dept.getId());
                treeVO.setChildren(subChildren);
                
                result.add(treeVO);
            }
        }

        return result;
    }
}
