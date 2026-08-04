#set(withLombok = entityConfig.isWithLombok())
#set(withSwagger = entityConfig.isWithSwagger())
#set(swaggerVersion = entityConfig.getSwaggerVersion())
#set(withActiveRecord = entityConfig.isWithActiveRecord())
#set(jdkVersion = entityConfig.getJdkVersion())
package #(entityPackageName);

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import java.util.UUID;

#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.media.Schema;
#end
#if(withLombok)
#if(entityConfig.isLombokAllArgsConstructorEnable())
import lombok.AllArgsConstructor;
#end
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
#if(entityConfig.isLombokNoArgsConstructorEnable())
import lombok.NoArgsConstructor;
#end
#end

/**
 * #(tableComment) 实体
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
#if(withLombok)
@Data
@Accessors(chain = true)
@Builder
#if(entityConfig.isLombokNoArgsConstructorEnable())
@NoArgsConstructor
#end
#if(entityConfig.isLombokAllArgsConstructorEnable())
@AllArgsConstructor
#end
@EqualsAndHashCode(callSuper = true)
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
@Schema(description = "#(tableComment)")
#end
@Table("#(tableName)")
public class #(entityClassName) extends BaseEntity {

#for(column : table.getColumns())
    #set(comment = javadocConfig.formatColumnComment(column.getComment()))
    #set(propertyName = column.getProperty())
    #if(propertyName != "created" && propertyName != "createdBy" && propertyName != "updated" && propertyName != "updatedBy" && propertyName != "version")
    #if(hasText(comment))
    /**
     * #(comment)
     */
    #end
    #if(column.isPrimaryKey())
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Schema(description = "#(column.getComment())")
    #end
    #if(column.isPrimaryKey())
    private UUID #(column.getProperty());
    #else
    private #(column.getPropertySimpleType()) #(column.getProperty());
    #end

    #end
#end
}
