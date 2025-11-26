#set(withSwagger = entityConfig.isWithSwagger())
#set(swaggerVersion = entityConfig.getSwaggerVersion())
#set(entityClassName = table.buildEntityClassName())
package #(dtoConfig.sourceDir);

import #(packageConfig.getEntityPackage()).#(entityClassName);
import io.github.linpeilie.annotations.AutoMapper;
#if(withSwagger && swaggerVersion.getName() == "FOX")
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end
#if(enableValidate)
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
@AutoMapper(target = #(entityClassName).class, reverseConvertGenerate = false)
public record #(className)(
#for(column : table.columns)
    #set(isLast = for.last)
    #if(column.getName() == "id")
    #else
        #set(comment = javadocConfig.formatColumnComment(column.comment))
        #if(hasText(comment))
        /* #(comment) */
        #end
        #if(enableValidate)
        #if(column.propertySimpleType == "String")
        #if(column.nullable == 0)
        @NotBlank
        #end
        @Size(max = #(column.rawLength))
        #end
        #if(column.propertySimpleType == "Integer" || column.propertySimpleType == "Long")
        #if(column.nullable == 0)
        @NotNull
        #end
        #end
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
) {
}