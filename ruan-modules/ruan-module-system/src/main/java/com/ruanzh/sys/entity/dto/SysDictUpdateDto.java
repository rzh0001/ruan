package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysDict;


/**
 * SysDictUpdateDto 字典更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictUpdateDto(
        /* 字典ID */
        @NotNull
        @Schema(description = "字典ID")
        Long id,
        /* 字典名称 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典名称")
        String dictName,
        /* 字典类型标识 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典类型标识")
        String dictType,
        /* 字典描述 */
        @Size(max = 500)
        @Schema(description = "字典描述")
        String description,
        /* 状态：0-禁用 1-启用 */
        @NotNull
        @Schema(description = "状态：0-禁用 1-启用")
        Integer status
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysDict实体
     */
    public SysDict toEntity(SysDict existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setDictName(this.dictName());
        existingEntity.setDictType(this.dictType());
        existingEntity.setDescription(this.description());
        existingEntity.setStatus(this.status());
        return existingEntity;
    }
}