package ${packageConfig.dtoPackage};

import lombok.Data;
import lombok.EqualsAndHashCode;
import javax.validation.constraints.*;

/**
 * ${table.comment} 更新 DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ${entity}UpdateDto extends ${entity}BaseDto {

    @NotNull(message = "ID不能为空", groups = Update.class)
    private Long id;

    <#list table.columns as column>
    <#if !column.isPrimaryKey && column.columnName != "create_time" && column.columnName != "update_time" && column.columnName != "id">
    /**
     * ${column.comment!}
     */
    <#if column.type == "String">
    @Size(max = ${column.size!255}, message = "${column.comment!}长度不能超过${column.size!255}个字符")
    </#if>
    private ${column.javaType} ${column.property};

    </#if>
    </#list>
}