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
import com.mybatisflex.core.BaseMapper;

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

}
