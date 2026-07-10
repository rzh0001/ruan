package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import java.util.List;
import static com.ruanzh.sys.entity.table.SysDictDataTableDef.SYS_DICT_DATA;

/**
 * 字典数据表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysDictDataServiceImpl  implements SysDictDataService{

    private final SysDictDataMapper sysDictDataMapper;

    @Override
    public BaseMapper<SysDictData> getMapper() {
        return sysDictDataMapper;
    }

    @Override
    public Class<SysDictData> getEntityClass() {
        return SysDictData.class;
    }

    @Override
    public SysDictData createCheck(SysDictData entity) {
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
        return entity;
    }

    @Override
    public SysDictData updateCheck(SysDictData entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    @Override
    public SysDictData deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysDictData entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "字典数据表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

    
    @Override
    public List<SysDictDataTreeVO> getTree() {
        // 查询所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allRecords = sysDictDataMapper.selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysDictDataTreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        return buildTree(treeVOs, null);
    }

    /**
     * 将实体转换为TreeVO
     */
    private SysDictDataTreeVO convertToTreeVO(SysDictData entity) {
        SysDictDataTreeVO treeVO = new SysDictDataTreeVO();
        treeVO.setId(entity.getId());
        treeVO.setDictCode(entity.getDictCode());
        treeVO.setDictLabel(entity.getDictLabel());
        treeVO.setDictValue(entity.getDictValue());
        treeVO.setParentId(entity.getParentId());
        treeVO.setSortOrder(entity.getSortOrder());
        treeVO.setTagColor(entity.getTagColor());
        treeVO.setRemark(entity.getRemark());
        return treeVO;
    }

    private List<SysDictDataTreeVO> buildTree(List<SysDictDataTreeVO> allRecords, Long parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 按父ID分组
        java.util.Map<Long, List<SysDictDataTreeVO>> recordMap = allRecords.stream()
                .collect(java.util.stream.Collectors.groupingBy(record -> {
                    Long pid = record.getParentId();
                    return (pid == null || pid == 0L) ? 0L : pid;
                }));
        
        // 为每个节点设置子节点
        for (SysDictDataTreeVO record : allRecords) {
            List<SysDictDataTreeVO> children = recordMap.get(record.getId());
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
