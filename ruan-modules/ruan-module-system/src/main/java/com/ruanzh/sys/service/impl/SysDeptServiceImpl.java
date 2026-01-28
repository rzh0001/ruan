package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.service.SysDeptService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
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
@RequiredArgsConstructor
public class SysDeptServiceImpl  implements SysDeptService{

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
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
        return entity;
    }

    @Override
    public SysDept updateCheck(SysDept entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    @Override
    public SysDept deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysDept entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("部门表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

    
    @Override
    public List<SysDeptTreeVO> getTree() {
        // 查询所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_DEPT.SORT_ORDER.asc(), SYS_DEPT.ID.asc());
        
        List<SysDept> allRecords = sysDeptMapper.selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysDeptTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        return buildTree(treeVOs, null);
    }

    /**
     * 将实体转换为TreeVO
     */
    private SysDeptTreeVO convertToTreeVO(SysDept entity) {
        SysDeptTreeVO treeVO = new SysDeptTreeVO();
        org.springframework.beans.BeanUtils.copyProperties(entity, treeVO);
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

}
