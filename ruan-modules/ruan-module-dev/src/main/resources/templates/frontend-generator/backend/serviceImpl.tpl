#set(isCacheExample = serviceImplConfig.cacheExample)
#set(primaryKey = table.getPrimaryKey().getProperty())
#set(entityClassName = table.buildEntityClassName())
#set(mapperVarName = firstCharToLowerCase(table.buildMapperClassName()))
package #(packageConfig.serviceImplPackage);

import #(packageConfig.entityPackage).#(table.buildEntityClassName());
import #(packageConfig.mapperPackage).#(table.buildMapperClassName());
#if(table.getGlobalConfig().isServiceGenerateEnable())
import #(packageConfig.servicePackage).#(table.buildServiceClassName());
#end
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;
#if(isTreeType)
import com.mybatisflex.core.query.QueryWrapper;
import #(packageConfig.entityPackage).vo.#(table.buildEntityClassName())TreeVO;
import java.util.List;
import static #(packageConfig.entityPackage).table.#(table.buildEntityClassName())TableDef.#(firstCharToUpperCase(camelToUnderline(table.buildEntityClassName())));
#end

/**
 * #(table.getComment()) 服务层实现。
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class #(table.buildServiceImplClassName()) #if(table.getGlobalConfig().isServiceGenerateEnable()) implements #(table.buildServiceClassName())#end {

    private final #(table.buildMapperClassName()) #(mapperVarName);

    @Override
    public BaseMapper<#(table.buildEntityClassName())> getMapper() {
        return #(mapperVarName);
    }

    @Override
    public Class<#(table.buildEntityClassName())> getEntityClass() {
        return #(table.buildEntityClassName()).class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public #(entityClassName) createCheck(#(entityClassName) entity) {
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
    public #(entityClassName) updateCheck(#(entityClassName) entity) {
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
    public #(entityClassName) deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        #(entityClassName) entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("#(table.getComment())不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

#if(isTreeType)
    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    @Override
    public List<#(entityClassName)TreeVO> getTree() {
        // 查询所有数据，按排序字段排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .orderBy(#(firstCharToUpperCase(camelToUnderline(table.buildEntityClassName()))).SORT_ORDER.asc(), #(firstCharToUpperCase(camelToUnderline(table.buildEntityClassName()))).ID.asc());
        
        List<#(entityClassName)> allRecords = #(mapperVarName).selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<#(entityClassName)TreeVO> treeVOs = allRecords.stream()
                .map(this::convertToTreeVO)
                .collect(java.util.stream.Collectors.toList());
        
        // 构建树形结构
        return buildTree(treeVOs, null);
    }

    /**
     * 将实体转换为TreeVO
     */
    private #(entityClassName)TreeVO convertToTreeVO(#(entityClassName) entity) {
        #(entityClassName)TreeVO treeVO = new #(entityClassName)TreeVO();
        org.springframework.beans.BeanUtils.copyProperties(entity, treeVO);
        return treeVO;
    }

    /**
     * 构建树形结构
     * 
     * @param allRecords 所有记录列表
     * @param parentId 父节点ID，null表示构建完整树
     * @return 树形结构列表
     */
    private List<#(entityClassName)TreeVO> buildTree(List<#(entityClassName)TreeVO> allRecords, Long parentId) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 按父ID分组
        java.util.Map<Long, List<#(entityClassName)TreeVO>> recordMap = allRecords.stream()
                .collect(java.util.stream.Collectors.groupingBy(record -> {
                    Long pid = record.getParentId();
                    return (pid == null || pid == 0L) ? 0L : pid;
                }));
        
        // 为每个节点设置子节点
        for (#(entityClassName)TreeVO record : allRecords) {
            List<#(entityClassName)TreeVO> children = recordMap.get(record.getId());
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
#end

}
