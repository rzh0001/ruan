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
import java.util.List;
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
     * 注意：此方法为基础实现，复杂的树形结构逻辑应在 BizService 中实现
     *
     * @return 树形结构列表
     */
    @Override
    public List<#(entityClassName)TreeVO> getTree() {
        // TODO: 实现树形结构查询逻辑
        // 建议：将复杂的树形结构逻辑移到 #(entityClassName)BizService 中实现
        throw new UnsupportedOperationException("树形结构查询未实现，请在 BizService 中实现此功能");
    }
#end

}
