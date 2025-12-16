#set(withSwagger = entityConfig.isWithSwagger())
#set(swaggerVersion = entityConfig.getSwaggerVersion())
#set(entityClassName = table.buildEntityClassName())
package #(packageConfig.basePackage).entity.vo;

#if(withSwagger && swaggerVersion.getName() == "FOX")
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end

#for(importClass : imports)
import #(importClass);
#end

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
#if(withSwagger && swaggerVersion.getName() == "FOX")
@ApiModel("#(classComment)")
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
@Schema(description = "#(classComment)")
#end
public record #(className)(
#for(column : table.columns)
    #set(isLast = for.last)
    #set(comment = javadocConfig.formatColumnComment(column.comment))
    #if(hasText(comment))
    /* #(comment) */
    #end
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiModelProperty("#(column.comment)")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "#(column.comment)")
    #end
    #if(isLast)
    #(column.propertySimpleType) #(column.property)
    #else
    #(column.propertySimpleType) #(column.property),
    #end
#end
) {
}