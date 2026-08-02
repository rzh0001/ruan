package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import java.util.List;
import static com.ruanzh.sys.entity.table.SysDeptTableDef.SYS_DEPT;

/**
 * 部门表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysDeptServiceImpl extends BaseServiceImpl<SysDeptMapper, SysDept> implements SysDeptService {

    /**
     * 缓存管理器：写入/删除后手动清空部门树缓存（Caffeine 本地缓存）
     */
    private final CacheManager cacheManager;

    public SysDeptServiceImpl(@Qualifier("caffeineCacheManager") CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Override
    public SysDept createCheck(SysDept entity) {
        log.debug("执行部门创建前检查和自动生成: {}", entity);
        
        // 1. 业务验证
        validateDeptCreation(entity);
        
        // 2. 自动生成部门编码（如果未提供）
        if (entity.getDeptCode() == null || entity.getDeptCode().trim().isEmpty()) {
            entity.setDeptCode(generateDeptCode(entity.getParentId()));
        }
        
        // 3. 自动生成部门层级和路径
        generateDeptLevelAndPath(entity);
        
        // 4. 设置默认值
        if (entity.getParentId() == null) {
            entity.setParentId(0L);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        
        log.debug("部门创建检查完成: code={}, level={}, path={}", 
                entity.getDeptCode(), entity.getDeptLevel(), entity.getDeptPath());
        
        return entity;
    }

    @Override
    public SysDept updateCheck(SysDept entity) {
        log.debug("执行部门更新前检查: {}", entity);
        
        // 1. 获取原部门信息
        SysDept existingDept = getById(entity.getId());
        if (existingDept == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "部门不存在，无法更新，ID: " + entity.getId());
        }
        
        // 2. 业务验证
        validateDeptUpdate(entity, existingDept);
        
        // 3. 检查父部门是否变更
        boolean parentChanged = !existingDept.getParentId().equals(entity.getParentId());
        
        if (parentChanged) {
            // 4. 重新生成层级和路径
            generateDeptLevelAndPath(entity);
            
            // 5. 标记需要更新子部门路径（updateSuccess 钩子中处理）
            entity.setChildrenPathNeedUpdate(true);
        }
        
        log.debug("部门更新检查完成: parentChanged={}, path={}", 
                parentChanged, entity.getDeptPath());
        
        return entity;
    }

    @Override
    public SysDept deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);

        // 检查实体是否存在
        SysDept entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "部门表不存在，无法删除，ID: " + id);
        }

        return entity;
    }

    /**
     * 更新成功后处理
     * 如果 childrenPathNeedUpdate 为 true，则递归更新所有子部门的路径和层级
     */
    @Override
    public void updateSuccess(SysDept entity) {
        if (entity.isChildrenPathNeedUpdate()) {
            log.info("部门父级已变更，开始递归更新子部门路径: id={}", entity.getId());
            updateChildrenPaths(entity);
        }
    }

    
    @Override
    @Cacheable(value = "sys:dept:tree", key = "'all'", cacheManager = "caffeineCacheManager")
    public List<SysDeptTreeVO> getTree() {
        // 查询所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_DEPT.SORT_ORDER.asc(), SYS_DEPT.ID.asc());
        
        List<SysDept> allRecords = getMapper().selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysDeptTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        return buildTree(treeVOs, null);
    }

    @Override
    public List<SysDept> listByParentId(Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.PARENT_ID.eq(parentId != null ? parentId : 0L))
                .orderBy(SYS_DEPT.SORT_ORDER.asc(), SYS_DEPT.ID.asc());
        
        return getMapper().selectListByQuery(queryWrapper);
    }

    @Override
    public boolean existsByNameAndParentId(String deptName, Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.DEPT_NAME.eq(deptName))
                .and(SYS_DEPT.PARENT_ID.eq(parentId != null ? parentId : 0L));
        
        return getMapper().selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByNameAndParentIdExcludeId(String deptName, Long parentId, Long excludeId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.DEPT_NAME.eq(deptName))
                .and(SYS_DEPT.PARENT_ID.eq(parentId != null ? parentId : 0L))
                .and(SYS_DEPT.ID.ne(excludeId));
        
        return getMapper().selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByDeptCode(String deptCode) {
        if (deptCode == null || deptCode.trim().isEmpty()) {
            return false;
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DEPT.DEPT_CODE.eq(deptCode));
        
        return getMapper().selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public int getMaxSequenceByParentId(Long parentId, String prefix) {
        // 使用 SQL 排序 + LIMIT 1 只在数据库层取最大编码，避免全量查询到 Java 层循环
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(SYS_DEPT.DEPT_CODE)
                .where(SYS_DEPT.PARENT_ID.eq(parentId != null ? parentId : 0L))
                .and(SYS_DEPT.DEPT_CODE.like(prefix + "%"))
                .orderBy(SYS_DEPT.DEPT_CODE.desc())
                .limit(1);
        
        List<SysDept> depts = getMapper().selectListByQuery(queryWrapper);
        if (depts.isEmpty()) {
            return 1;
        }
        
        String maxCode = depts.get(0).getDeptCode();
        try {
            String sequenceStr = maxCode.substring(prefix.length());
            return Integer.parseInt(sequenceStr) + 1;
        } catch (NumberFormatException e) {
            // 如果最大编码非数字后缀，则从1开始
            return 1;
        }
    }

    /**
     * 生成部门编码
     * 规则：父部门编码 + 序号（如：DEPT001, IT001, IT001001）
     */
    private String generateDeptCode(Long parentId) {
        String prefix;
        
        if (parentId == null || parentId == 0) {
            // 顶级部门，使用 DEPT 前缀
            prefix = "DEPT";
        } else {
            // 子部门，使用父部门编码作为前缀
            SysDept parentDept = getById(parentId);
            if (parentDept == null) {
                throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "父部门不存在，ID: " + parentId);
            }
            prefix = parentDept.getDeptCode();
        }

        // 查询同级部门的最大编码序号
        int maxSequence = getMaxSequenceByParentId(parentId, prefix);
        
        // 生成新编码：前缀 + 三位序号
        return String.format("%s%03d", prefix, maxSequence);
    }

    /**
     * 保存后更新部门路径
     */
    private void updateDeptPathAfterSave(SysDept savedEntity) {
        String currentPath = savedEntity.getDeptPath();
        String finalPath;
        
        if (savedEntity.getParentId() == null || savedEntity.getParentId() == 0) {
            // 顶级部门，路径就是自己的ID
            finalPath = savedEntity.getId().toString();
        } else {
            // 子部门，补充自己的ID
            if (currentPath.endsWith(",")) {
                finalPath = currentPath + savedEntity.getId();
            } else {
                finalPath = currentPath;
            }
        }
        
        // 如果路径发生变化，更新数据库
        if (!finalPath.equals(currentPath)) {
            savedEntity.setDeptPath(finalPath);
            // 直接更新数据库，避免触发updateCheck
            getMapper().update(savedEntity);
        }
    }

    /**
     * 更新所有子部门的路径（递归）
     */
    private void updateChildrenPaths(SysDept parentDept) {
        List<SysDept> children = listByParentId(parentDept.getId());
        
        for (SysDept child : children) {
            // 重新生成子部门的路径
            String newPath = parentDept.getDeptPath() + "," + child.getId();
            child.setDeptPath(newPath);
            child.setDeptLevel(parentDept.getDeptLevel() + 1);
            
            // 直接更新数据库
            getMapper().update(child);
            
            // 递归更新孙部门
            updateChildrenPaths(child);
        }
    }

    /**
     * 将实体转换为TreeVO
     */
    private SysDeptTreeVO convertToTreeVO(SysDept entity) {
        SysDeptTreeVO treeVO = new SysDeptTreeVO();
        treeVO.setId(entity.getId());
        treeVO.setDeptName(entity.getDeptName());
        treeVO.setParentId(entity.getParentId());
        treeVO.setDeptCode(entity.getDeptCode());
        treeVO.setDeptLevel(entity.getDeptLevel());
        treeVO.setDeptPath(entity.getDeptPath());
        treeVO.setLeaderAccountId(entity.getLeaderAccountId());
        treeVO.setPhone(entity.getPhone());
        treeVO.setEmail(entity.getEmail());
        treeVO.setStatus(entity.getStatus());
        treeVO.setSortOrder(entity.getSortOrder());
        return treeVO;
    }

    private List<SysDeptTreeVO> buildTree(List<SysDeptTreeVO> allRecords, Long parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 按父ID分组
        java.util.Map<Long, List<SysDeptTreeVO>> recordMap = allRecords.stream()
                .collect(java.util.stream.Collectors.groupingBy(record -> {
                    Long pid = record.getParentId();
                    return (pid == null || pid == 0L) ? 0L : pid;
                }));
        
        // 为每个节点设置子节点
        for (SysDeptTreeVO record : allRecords) {
            List<SysDeptTreeVO> children = recordMap.get(record.getId());
            if (children != null && !children.isEmpty()) {
                record.setChildren(children);
            }
        }
        
        // 如果指定了parentId，返回该父节点的子节点
        if (parentId != null) {
            return recordMap.getOrDefault(parentId, new java.util.ArrayList<>());
        }
        
        // 否则返回顶级节点（parentId为0或null的节点）
        return recordMap.getOrDefault(0L, new java.util.ArrayList<>());
    }

    /**
     * 生成部门层级和路径
     */
    private void generateDeptLevelAndPath(SysDept dept) {
        Long parentId = dept.getParentId();
        
        if (parentId == null || parentId == 0) {
            // 顶级部门
            dept.setDeptLevel(1);
            // 路径在保存后设置为ID本身
            dept.setDeptPath(""); // 临时设置为空，保存后更新
        } else {
            // 子部门
            SysDept parentDept = getById(parentId);
            if (parentDept == null) {
                throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "父部门不存在，ID: " + parentId);
            }
            
            dept.setDeptLevel(parentDept.getDeptLevel() + 1);
            
            // 构建路径：父路径 + 当前ID（保存后更新）
            String parentPath = parentDept.getDeptPath();
            if (parentPath == null || parentPath.trim().isEmpty()) {
                parentPath = parentDept.getId().toString();
            }
            dept.setDeptPath(parentPath + ","); // 临时设置，保存后补充ID
        }
    }

    /**
     * 验证部门创建
     */
    private void validateDeptCreation(SysDept entity) {
        // 1. 验证部门名称唯一性（同级）
        if (existsByNameAndParentId(entity.getDeptName(), entity.getParentId())) {
            throw new BusinessException("同级部门名称不能重复: " + entity.getDeptName());
        }

        // 2. 验证部门编码唯一性（如果提供了编码）
        if (entity.getDeptCode() != null && !entity.getDeptCode().trim().isEmpty() && 
            existsByDeptCode(entity.getDeptCode())) {
            throw new BusinessException("部门编码已存在: " + entity.getDeptCode());
        }

        // 3. 验证父部门存在性
        if (entity.getParentId() != null && entity.getParentId() > 0) {
            SysDept parentDept = getById(entity.getParentId());
            if (parentDept == null) {
                throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "父部门不存在，ID: " + entity.getParentId());
            }
            if (parentDept.getStatus() != 1) {
                throw new BusinessException("父部门已停用，无法添加子部门");
            }
        }
    }

    /**
     * 验证部门更新
     */
    private void validateDeptUpdate(SysDept entity, SysDept existingDept) {
        // 1. 验证部门名称唯一性（同级，排除自己）
        if (!existingDept.getDeptName().equals(entity.getDeptName()) &&
            existsByNameAndParentIdExcludeId(entity.getDeptName(), entity.getParentId(), entity.getId())) {
            throw new BusinessException("同级部门名称不能重复: " + entity.getDeptName());
        }

        // 2. 验证不能将部门设置为自己的子部门
        if (entity.getParentId() != null && entity.getParentId().equals(entity.getId())) {
            throw new BusinessException("不能将部门设置为自己的父部门");
        }

        // 3. 验证不能将部门移动到自己的子部门下
        if (entity.getParentId() != null && entity.getParentId() > 0) {
            String currentPath = existingDept.getDeptPath();
            SysDept targetParent = getById(entity.getParentId());
            if (targetParent != null && targetParent.getDeptPath() != null &&
                targetParent.getDeptPath().contains(entity.getId().toString())) {
                throw new BusinessException("不能将部门移动到自己的子部门下");
            }
        }
    }

    /**
     * 清空部门树缓存
     * 由 BaseServiceImpl 在创建/更新/删除后自动调用，也可手动调用
     */
    @Override
    public void clearCache() {
        Cache cache = cacheManager.getCache("sys:dept:tree");
        if (cache != null) {
            cache.clear();
            log.debug("已清空部门树缓存 sys:dept:tree");
        }
    }

}