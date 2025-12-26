package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.service.SysDictDataService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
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

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysDictData createCheck(SysDictData entity) {
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
        return entity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysDictData updateCheck(SysDictData entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    @Override
    public SysDictData deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        SysDictData entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("字典数据表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

    /**
     * 重写分页查询方法，支持自定义查询条件
     */
    @Override
    public Page<SysDictData> pageWithQuery(Page<SysDictData> page, Object queryDto) {
        QueryWrapper queryWrapper = buildQueryConditions(queryDto);
        return getMapper().paginate(page, queryWrapper);
    }

    /**
     * 重写列表查询方法，支持自定义查询条件
     */
    @Override
    public List<SysDictData> listWithQuery(Object queryDto) {
        QueryWrapper queryWrapper = buildQueryConditions(queryDto);
        return getMapper().selectListByQuery(queryWrapper);
    }

    /**
     * 重写统计查询方法，支持自定义查询条件
     */
    @Override
    public long countWithQuery(Object queryDto) {
        QueryWrapper queryWrapper = buildQueryConditions(queryDto);
        return getMapper().selectCountByQuery(queryWrapper);
    }

    /**
     * 构建查询条件
     * 
     * @param queryDto 查询参数
     * @return 查询条件
     */
    private QueryWrapper buildQueryConditions(Object queryDto) {
        if (!(queryDto instanceof com.ruanzh.sys.entity.dto.SysDictDataQueryDto)) {
            return QueryWrapper.create();
        }
        
        com.ruanzh.sys.entity.dto.SysDictDataQueryDto dto = 
            (com.ruanzh.sys.entity.dto.SysDictDataQueryDto) queryDto;
        
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 字典类型标识
        if (dto.dictType() != null && !dto.dictType().trim().isEmpty()) {
            queryWrapper.and(SYS_DICT_DATA.DICT_TYPE.eq(dto.dictType()));
        }
        
        // 字典标签
        if (dto.dictLabel() != null && !dto.dictLabel().trim().isEmpty()) {
            queryWrapper.and(SYS_DICT_DATA.DICT_LABEL.like(dto.dictLabel()));
        }
        
        // 字典键值
        if (dto.dictValue() != null && !dto.dictValue().trim().isEmpty()) {
            queryWrapper.and(SYS_DICT_DATA.DICT_VALUE.like(dto.dictValue()));
        }
        
        // 父级字典ID
        if (dto.parentId() != null) {
            queryWrapper.and(SYS_DICT_DATA.PARENT_ID.eq(dto.parentId()));
        }
        
        // 状态
        if (dto.status() != null) {
            queryWrapper.and(SYS_DICT_DATA.STATUS.eq(dto.status()));
        }
        
        // 默认排序
        queryWrapper.orderBy(SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        return queryWrapper;
    }

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    @Override
    public List<SysDictDataTreeVO> getTree() {
        // 查询所有数据并按树形结构排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.STATUS.eq(1))
                .orderBy(SYS_DICT_DATA.PARENT_ID.asc(), SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allList = sysDictDataMapper.selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysDictDataTreeVO> allTreeNodes = allList.stream()
                .map(SysDictDataTreeVO::of)
                .collect(Collectors.toList());
        
        // 构建树形结构
        return buildTree(allTreeNodes, 0L);
    }

    /**
     * 根据字典类型获取树形结构数据
     *
     * @param dictType 字典类型标识
     * @return 树形结构列表
     */
    @Override
    public List<SysDictDataTreeVO> getTreeByDictType(String dictType) {
        // 查询指定字典类型的数据并按树形结构排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_TYPE.eq(dictType))
                .and(SYS_DICT_DATA.STATUS.eq(1))
                .orderBy(SYS_DICT_DATA.PARENT_ID.asc(), SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        List<SysDictData> allList = sysDictDataMapper.selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<SysDictDataTreeVO> allTreeNodes = allList.stream()
                .map(SysDictDataTreeVO::of)
                .collect(Collectors.toList());
        
        // 构建树形结构
        return buildTree(allTreeNodes, 0L);
    }

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictType 字典类型标识
     * @return 字典数据列表
     */
    @Override
    public List<SysDictData> getListByDictType(String dictType) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_DICT_DATA.DICT_TYPE.eq(dictType))
                .and(SYS_DICT_DATA.STATUS.eq(1))
                .orderBy(SYS_DICT_DATA.SORT_ORDER.asc(), SYS_DICT_DATA.ID.asc());
        
        return sysDictDataMapper.selectListByQuery(queryWrapper);
    }
    
    /**
     * 构建树形结构
     *
     * @param allNodes 所有节点
     * @param parentId 父节点ID
     * @return 树形结构列表
     */
    private List<SysDictDataTreeVO> buildTree(List<SysDictDataTreeVO> allNodes, Long parentId) {
        List<SysDictDataTreeVO> result = new ArrayList<>();
        
        for (SysDictDataTreeVO node : allNodes) {
            Long nodeParentId = node.parentId();
            // 处理根节点（parentId为null或0）
            if ((parentId == null || parentId == 0L) && (nodeParentId == null || nodeParentId == 0L)) {
                // 递归构建子树
                List<SysDictDataTreeVO> children = buildTree(allNodes, node.id());
                // 创建新的TreeVO实例，包含子节点
                SysDictDataTreeVO treeNode = new SysDictDataTreeVO(
                    node.id(),
                    node.dictType(),
                    node.dictLabel(),
                    node.dictValue(),
                    node.parentId(),
                    node.levelPath(),
                    node.sortOrder(),
                    node.cssClass(),
                    node.listClass(),
                    node.isDefault(),
                    node.status(),
                    node.remark(),
                    children
                );
                result.add(treeNode);
            } else if (nodeParentId != null && nodeParentId.equals(parentId)) {
                // 递归构建子树
                List<SysDictDataTreeVO> children = buildTree(allNodes, node.id());
                // 创建新的TreeVO实例，包含子节点
                SysDictDataTreeVO treeNode = new SysDictDataTreeVO(
                    node.id(),
                    node.dictType(),
                    node.dictLabel(),
                    node.dictValue(),
                    node.parentId(),
                    node.levelPath(),
                    node.sortOrder(),
                    node.cssClass(),
                    node.listClass(),
                    node.isDefault(),
                    node.status(),
                    node.remark(),
                    children
                );
                result.add(treeNode);
            }
        }
        
        return result;
    }

}
