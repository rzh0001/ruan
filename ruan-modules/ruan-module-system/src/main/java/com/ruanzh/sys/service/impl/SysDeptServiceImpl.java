package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import static com.ruanzh.sys.entity.table.SysDeptTableDef.SYS_DEPT;

import java.io.Serializable;
import java.util.List;
import java.util.ArrayList;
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
public class SysDeptServiceImpl implements SysDeptService {

    private final SysDeptMapper sysDeptMapper;

    @Override
    public BaseMapper<SysDept> getMapper() {
        return sysDeptMapper;
    }

    @Override
    public Class<SysDept> getEntityClass() {
        return SysDept.class;
    }

    @Override
    public SysDept createCheck(SysDept entity) {
        // 创建部门前的业务逻辑处理
        validateDeptData(entity);
        
        // 设置部门层级和路径
        setupDeptLevelAndPath(entity);
        
        // 检查部门编码唯一性
        if (entity.getDeptCode() != null && !entity.getDeptCode().trim().isEmpty()) {
            validateDeptCodeUnique(entity.getDeptCode(), null);
        }
        
        // 设置默认值
        if (entity.getStatus() == null) {
            entity.setStatus(1); // 默认启用
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        
        return entity;
    }

    @Override
    public SysDept updateCheck(SysDept entity) {
        // 更新部门前的业务逻辑处理
        validateDeptData(entity);
        
        // 检查是否修改了父部门
        SysDept existingDept = getById(entity.getId());
        if (existingDept == null) {
            throw new BusinessException("部门不存在");
        }
        
        // 检查部门编码唯一性
        if (entity.getDeptCode() != null && !entity.getDeptCode().trim().isEmpty()) {
            validateDeptCodeUnique(entity.getDeptCode(), entity.getId());
        }
        
        // 如果修改了父部门，需要重新计算层级和路径
        if (!existingDept.getParentId().equals(entity.getParentId())) {
            // 检查不能将部门设置为自己的子部门
            validateNotSetSelfAsChild(entity.getId(), entity.getParentId());
            
            // 重新设置部门层级和路径
            setupDeptLevelAndPath(entity);
            
            // 更新所有子部门的层级和路径
            updateChildDeptLevelAndPath(entity.getId());
        }
        
        return entity;
    }

    @Override
    public SysDept deleteCheck(Serializable id) {
        // 获取要删除的部门
        SysDept dept = getById(id);
        if (dept == null) {
            throw new BusinessException("部门不存在，无法删除，ID: " + id);
        }
        
        // 检查是否有子部门
        long childCount = countByParentId((Long) id);
        if (childCount > 0) {
            throw new BusinessException("该部门下还有子部门，无法删除");
        }
        
        // 检查是否有关联的账户
        // TODO: 这里需要检查sys_account表中是否有使用该部门的账户
        // long accountCount = accountService.countByDeptId(id);
        // if (accountCount > 0) {
        //     throw new BusinessException("该部门下还有账户，无法删除");
        // }
        
        return dept;
    }

    @Override
    public void deleteSuccess(SysDept entity) {
        // 删除成功后的处理
        // 可以在这里添加日志记录、缓存清理等操作
        // 例如：清理部门相关的缓存
        // cacheManager.evict("dept_tree");
        // 记录删除日志
        // logService.recordDeleteLog("部门", entity.getId(), entity.getDeptName());
    }

    @Override
    public List<SysDept> batchDeleteCheck(List<? extends Serializable> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("删除ID列表不能为空");
        }
        
        // 检查所有部门是否存在
        List<SysDept> depts = listByIds(ids);
        if (depts.size() != ids.size()) {
            throw new BusinessException("部分部门不存在，无法批量删除");
        }
        
        // 检查每个部门是否可以删除
        for (SysDept dept : depts) {
            // 检查是否有子部门
            long childCount = countByParentId(dept.getId());
            if (childCount > 0) {
                throw new BusinessException("部门【" + dept.getDeptName() + "】下还有子部门，无法删除");
            }
            
            // 检查是否有关联的账户
            // TODO: 这里需要检查sys_account表中是否有使用该部门的账户
            // long accountCount = accountService.countByDeptId(dept.getId());
            // if (accountCount > 0) {
            //     throw new BusinessException("部门【" + dept.getDeptName() + "】下还有账户，无法删除");
            // }
        }
        
        return depts;
    }

    @Override
    public void batchDeleteSuccess(List<SysDept> entities) {
        // 批量删除成功后的处理
        // 可以在这里添加批量日志记录、缓存清理等操作
        // 例如：清理部门相关的缓存
        // cacheManager.evict("dept_tree");
        // 批量记录删除日志
        // for (SysDept dept : entities) {
        //     logService.recordDeleteLog("部门", dept.getId(), dept.getDeptName());
        // }
    }

    @Override
    public List<SysDeptTreeVO> getDeptTree() {
        // 获取所有启用的部门
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.STATUS.eq(1))
                .orderBy(SYS_DEPT.SORT_ORDER.asc(), SYS_DEPT.ID.asc());
        
        List<SysDept> allDepts = sysDeptMapper.selectListByQuery(queryWrapper);
        
        // 转换为树形结构
        return buildDeptTree(allDepts, 0L);
    }

    @Override
    public List<Long> getChildDeptIds(Long deptId) {
        List<Long> result = new ArrayList<>();
        collectChildDeptIds(deptId, result);
        return result;
    }

    @Override
    public List<Long> getManagedDeptIds(Long accountId) {
        // 查找该账户作为主管的部门
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.LEADER_ACCOUNT_ID.eq(accountId))
                .and(SYS_DEPT.STATUS.eq(1));
        
        List<SysDept> managedDepts = sysDeptMapper.selectListByQuery(queryWrapper);
        
        List<Long> result = new ArrayList<>();
        for (SysDept dept : managedDepts) {
            result.add(dept.getId());
            // 添加所有子部门
            result.addAll(getChildDeptIds(dept.getId()));
        }
        
        return result;
    }

    /**
     * 验证部门数据
     */
    private void validateDeptData(SysDept entity) {
        if (entity.getDeptName() == null || entity.getDeptName().trim().isEmpty()) {
            throw new BusinessException("部门名称不能为空");
        }
        
        if (entity.getParentId() == null) {
            entity.setParentId(0L); // 顶级部门的父ID为0
        }
    }

    /**
     * 设置部门层级和路径
     */
    private void setupDeptLevelAndPath(SysDept entity) {
        if (entity.getParentId() == 0L) {
            // 顶级部门
            entity.setDeptLevel(1);
            entity.setDeptPath("0");
        } else {
            // 获取父部门信息
            SysDept parentDept = getById(entity.getParentId());
            if (parentDept == null) {
                throw new BusinessException("父部门不存在");
            }
            
            entity.setDeptLevel(parentDept.getDeptLevel() + 1);
            entity.setDeptPath(parentDept.getDeptPath() + "," + parentDept.getId());
        }
    }

    /**
     * 验证部门编码唯一性
     */
    private void validateDeptCodeUnique(String deptCode, Long excludeId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.DEPT_CODE.eq(deptCode));
        
        if (excludeId != null) {
            queryWrapper.and(SYS_DEPT.ID.ne(excludeId));
        }
        
        long count = sysDeptMapper.selectCountByQuery(queryWrapper);
        if (count > 0) {
            throw new BusinessException("部门编码已存在");
        }
    }

    /**
     * 验证不能将部门设置为自己的子部门
     */
    private void validateNotSetSelfAsChild(Long deptId, Long parentId) {
        if (deptId.equals(parentId)) {
            throw new BusinessException("不能将部门设置为自己的父部门");
        }
        
        // 检查是否设置为自己的子部门
        List<Long> childIds = getChildDeptIds(deptId);
        if (childIds.contains(parentId)) {
            throw new BusinessException("不能将部门设置为自己的子部门");
        }
    }

    /**
     * 更新子部门的层级和路径
     */
    private void updateChildDeptLevelAndPath(Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.PARENT_ID.eq(parentId));
        
        List<SysDept> childDepts = sysDeptMapper.selectListByQuery(queryWrapper);
        
        for (SysDept childDept : childDepts) {
            setupDeptLevelAndPath(childDept);
            sysDeptMapper.update(childDept);
            
            // 递归更新子部门的子部门
            updateChildDeptLevelAndPath(childDept.getId());
        }
    }

    /**
     * 统计指定父部门下的子部门数量
     */
    private long countByParentId(Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.PARENT_ID.eq(parentId));
        
        return sysDeptMapper.selectCountByQuery(queryWrapper);
    }

    /**
     * 构建部门树
     */
    private List<SysDeptTreeVO> buildDeptTree(List<SysDept> allDepts, Long parentId) {
        List<SysDeptTreeVO> result = new ArrayList<>();
        
        // 按父ID分组
        Map<Long, List<SysDept>> deptMap = allDepts.stream()
                .collect(Collectors.groupingBy(dept -> dept.getParentId() == null ? 0L : dept.getParentId()));
        
        List<SysDept> children = deptMap.get(parentId);
        if (children != null) {
            for (SysDept dept : children) {
                SysDeptTreeVO treeNode = new SysDeptTreeVO();
                // 复制属性
                treeNode.setId(dept.getId());
                treeNode.setDeptName(dept.getDeptName());
                treeNode.setParentId(dept.getParentId());
                treeNode.setDeptCode(dept.getDeptCode());
                treeNode.setDeptLevel(dept.getDeptLevel());
                treeNode.setDeptPath(dept.getDeptPath());
                treeNode.setLeaderAccountId(dept.getLeaderAccountId());
                treeNode.setPhone(dept.getPhone());
                treeNode.setEmail(dept.getEmail());
                treeNode.setStatus(dept.getStatus());
                treeNode.setSortOrder(dept.getSortOrder());
                treeNode.setCreated(dept.getCreated());
                treeNode.setCreatedBy(dept.getCreatedBy());
                treeNode.setUpdated(dept.getUpdated());
                treeNode.setUpdatedBy(dept.getUpdatedBy());
                treeNode.setVersion(dept.getVersion());
                
                // 递归构建子树
                treeNode.setChildren(buildDeptTree(allDepts, dept.getId()));
                
                result.add(treeNode);
            }
        }
        
        return result;
    }

    /**
     * 递归收集子部门ID
     */
    private void collectChildDeptIds(Long parentId, List<Long> result) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.PARENT_ID.eq(parentId));
        
        List<SysDept> childDepts = sysDeptMapper.selectListByQuery(queryWrapper);
        
        for (SysDept childDept : childDepts) {
            result.add(childDept.getId());
            // 递归收集子部门的子部门
            collectChildDeptIds(childDept.getId(), result);
        }
    }
}