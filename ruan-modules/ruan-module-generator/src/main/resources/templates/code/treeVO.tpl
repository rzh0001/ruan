#set(tableComment = table.getComment())
#set(entityClassName = table.buildEntityClassName())
#set(treeVOClassName = entityClassName + "TreeVO")
package #(packageConfig.entityPackage).vo;

import #(packageConfig.entityPackage).#(entityClassName);
#if(withSwagger && swaggerVersion.getName() == "FOX")
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end
import java.util.List;
import java.util.ArrayList;
#for(column : table.columns)
#if(column.propertyType == "Date")
import java.util.Date;
#break
#end
#end
#for(column : table.columns)
#if(column.propertySimpleType == "BigDecimal")
import java.math.BigDecimal;
#break
#end
#end
#for(column : table.columns)
#if(column.propertySimpleType == "LocalDateTime")
import java.time.LocalDateTime;
#break
#end
#end
#for(column : table.columns)
#if(column.propertySimpleType == "LocalDate")
import java.time.LocalDate;
#break
#end
#end
#for(column : table.columns)
#if(column.propertySimpleType == "LocalTime")
import java.time.LocalTime;
#break
#end
#end

/**
 * #(tableComment)树形视图对象
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
#if(withSwagger && swaggerVersion.getName() == "FOX")
@ApiModel("#(tableComment)树形视图对象")
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
@Schema(description = "#(tableComment)树形视图对象")
#end
public record #(treeVOClassName)(
#for(column : table.columns)
#if(column.property != "created" && column.property != "createdBy" && column.property != "updated" && column.property != "updatedBy" && column.property != "version")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiModelProperty("#(processColumnComment(column.comment))")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "#(processColumnComment(column.comment))")
    #end
    #(column.propertySimpleType) #(column.property),

#end
#end
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiModelProperty("子节点列表")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "子节点列表")
    #end
    List<#(treeVOClassName)> children
) {
    
    /**
     * 创建树形节点（不含子节点）
     */
    public static #(treeVOClassName) of(#(entityClassName) entity) {
        if (entity == null) {
            return null;
        }
        
        return new #(treeVOClassName)(
#for(column : table.columns)
#if(column.property != "created" && column.property != "createdBy" && column.property != "updated" && column.property != "updatedBy" && column.property != "version")
            entity.get#(firstCharToUpperCase(column.property))(),

#end
#end
            new ArrayList<>()
        );
    }
    
    /**
     * 添加子节点
     */
    public #(treeVOClassName) addChild(#(treeVOClassName) child) {
        if (child != null) {
            this.children.add(child);
        }
        return this;
    }
    
    /**
     * 添加多个子节点
     */
    public #(treeVOClassName) addChildren(List<#(treeVOClassName)> children) {
        if (children != null && !children.isEmpty()) {
            this.children.addAll(children);
        }
        return this;
    }
}