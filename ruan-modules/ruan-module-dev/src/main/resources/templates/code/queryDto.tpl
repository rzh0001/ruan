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
    #set(isCommonField = column.property == "id" || column.property == "created" || column.property == "createdBy" || column.property == "updated" || column.property == "updatedBy" || column.property == "version")
    #if(!isCommonField)
        #set(comment = javadocConfig.formatColumnComment(column.comment))
        #if(hasText(comment))
        /* #(comment) */
        #end
        #if(enableValidate && column.propertySimpleType == "String")
        @Size(max = #(column.rawLength))
        #end
        #if(withSwagger && swaggerVersion.getName() == "FOX")
        @ApiModelProperty("#(column.comment)")
        #end
        #if(withSwagger && swaggerVersion.getName() == "DOC")
        @Schema(description = "#(column.comment)")
        #end
        #(column.propertySimpleType) #(column.property),
    #end
#end
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}