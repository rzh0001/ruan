#set(withSwagger = entityConfig.isWithSwagger())
#set(swaggerVersion = entityConfig.getSwaggerVersion())
#set(entityClassName = table.buildEntityClassName())
package #(package);

#for(importClass : imports)
import #(importClass);
#end
import #(packageConfig.getEntityPackage()).#(entityClassName);
import io.github.linpeilie.annotations.AutoMapper;


/**
 * #(classComment)
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
@AutoMapper(target = #(entityClassName).class)
public record #(className) (
#for(column : table.columns)
    #set(isLast = for.last)
    #if(column.getName() == "id")
    #else
        #set(comment = javadocConfig.formatColumnComment(column.comment))
        #if(hasText(comment))
        /* #(comment) */
        #end
        #if(isLast)
        #(column.propertySimpleType) #(column.property)
        #else
        #(column.propertySimpleType) #(column.property),
        #end
    #end
#end
){}