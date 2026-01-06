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
import #(packageConfig.entityPackage).vo.#(table.buildEntityClassName())TreeVO;
import com.mybatisflex.core.query.QueryWrapper;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import static #(packageConfig.entityPackage).table.#(table.buildEntityClassName())TableDef.#(camelToUnderline(table.buildEntityClassName()).toUpperCase());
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
        // 查询所有数据并按树形结构排序
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(#(camelToUnderline(table.buildEntityClassName()).toUpperCase()).STATUS.eq(1))
                .orderBy(#(camelToUnderline(table.buildEntityClassName()).toUpperCase()).PARENT_ID.asc(), #(camelToUnderline(table.buildEntityClassName()).toUpperCase()).SORT_ORDER.asc(), #(camelToUnderline(table.buildEntityClassName()).toUpperCase()).ID.asc());
        
        List<#(entityClassName)> allList = #(mapperVarName).selectListByQuery(queryWrapper);
        
        // 转换为TreeVO
        List<#(entityClassName)TreeVO> allTreeNodes = allList.stream()
                .map(#(entityClassName)TreeVO::of)
                .collect(Collectors.toList());
        
        // 构建树形结构
        return buildTree(allTreeNodes, 0L);
    }
    
    /**
     * 构建树形结构
     *
     * @param allNodes 所有节点
     * @param parentId 父节点ID
     * @return 树形结构列表
     */
    private List<#(entityClassName)TreeVO> buildTree(List<#(entityClassName)TreeVO> allNodes, Long parentId) {
        List<#(entityClassName)TreeVO> result = new ArrayList<>();
        
        for (#(entityClassName)TreeVO node : allNodes) {
            Long nodeParentId = node.parentId();
            // 处理根节点（parentId为null或0）
            if ((parentId == null || parentId == 0L) && (nodeParentId == null || nodeParentId == 0L)) {
                // 递归构建子树
                List<#(entityClassName)TreeVO> children = buildTree(allNodes, node.id());
                // 创建新的TreeVO实例，包含子节点
                #(entityClassName)TreeVO treeNode = new #(entityClassName)TreeVO(
#for(column : table.columns)
#if(column.property != "created" && column.property != "createdBy" && column.property != "updated" && column.property != "updatedBy" && column.property != "version")
                    node.#(column.property)(),
#end
#end
                    children
                );
                result.add(treeNode);
            } else if (nodeParentId != null && nodeParentId.equals(parentId)) {
                // 递归构建子树
                List<#(entityClassName)TreeVO> children = buildTree(allNodes, node.id());
                // 创建新的TreeVO实例，包含子节点
                #(entityClassName)TreeVO treeNode = new #(entityClassName)TreeVO(
#for(column : table.columns)
#if(column.property != "created" && column.property != "createdBy" && column.property != "updated" && column.property != "updatedBy" && column.property != "version")
                    node.#(column.property)(),
#end
#end
                    children
                );
                result.add(treeNode);
            }
        }
        
        return result;
    }
#end

}
