package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysDict;

/**
 * 字典表创建DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典表创建DTO")
public record SysDictCreateDto(
    
    @NotBlank(message = "字典名称不能为空")
    @Size(max = 100, message = "字典名称长度不能超过100个字符")
    @Schema(description = "字典名称")
    String dictName,
    
    @NotBlank(message = "字典标识不能为空")
    @Size(max = 40, message = "字典标识长度不能超过40个字符")
    @Schema(description = "字典标识")
    String dictCode,
    
    @Size(max = 500, message = "字典描述长度不能超过500个字符")
    @Schema(description = "字典描述")
    String description
) {
    
    /**
     * 转换为实体对象
     * 
     * @return SysDict实体
     */
    public SysDict toEntity() {
        SysDict entity = new SysDict();
        entity.setDictName(this.dictName());
        entity.setDictCode(this.dictCode());
        entity.setDescription(this.description());
        return entity;
    }
}
