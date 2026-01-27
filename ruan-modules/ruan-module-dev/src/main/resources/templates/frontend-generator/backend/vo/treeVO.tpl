#set(tableComment = table.getComment())
#set(entityClassName = table.buildEntityClassName())
#set(treeVOClassName = entityClassName + "TreeVO")
package #(packageConfig.entityPackage).vo;

#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

/**
 * #(treeVOClassName) #(tableComment)树形视图对象
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
@Data
@Accessors(chain = true)
#if(withSwagger && swaggerVersion.getName() == "DOC")
@Schema(description = "#(treeVOClassName) #(tableComment)树形视图对象")
#end
public class #(treeVOClassName) {

#for(column : table.getColumns())
#if(column.property != "created" && column.property != "createdBy" && column.property != "updated" && column.property != "updatedBy" && column.property != "version")
    /**
     * #(processColumnComment(column.comment))
     */
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "#(processColumnComment(column.comment))")
    #end
    private #(column.propertySimpleType) #(column.property);

#end
#end
    /**
     * 子节点列表
     */
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "子节点列表")
    #end
    private List<#(treeVOClassName)> children;
}
