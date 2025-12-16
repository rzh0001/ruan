#set(withSwagger = entityConfig.isWithSwagger())
#set(swaggerVersion = entityConfig.getSwaggerVersion())
#set(entityClassName = table.buildEntityClassName())
package #(packageConfig.basePackage).entity.dto;

#if(withSwagger && swaggerVersion.getName() == "FOX")
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end
#if(enableValidate)
import jakarta.validation.constraints.Size;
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
public record #(className)(
#for(column : table.columns)
    #set(isLast = for.last)
    #if(column.propertySimpleType == "String" && (column.property.contains("name") || column.property.contains("Name") || column.property == "loginName" || column.property == "nickname"))
        #set(comment = javadocConfig.formatColumnComment(column.comment))
        #if(hasText(comment))
        /* #(comment) */
        #end
        #if(enableValidate)
        @Size(max = #(column.rawLength))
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
#end
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}