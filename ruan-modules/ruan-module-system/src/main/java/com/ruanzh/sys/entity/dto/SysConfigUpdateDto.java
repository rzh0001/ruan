package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysConfig;


/**
 * SysConfigUpdateDto 系统配置更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysConfigUpdateDto(
        /* 主键ID */
        @NotNull
        @Schema(description = "主键ID")
        Long id,
        /* 模块 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "模块")
        String module,
        /* 配置组 */
        @Size(max = 30)
        @Schema(description = "配置组")
        String group,
        /* 键 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "键")
        String code,
        /* 值 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "值")
        String value,
        /* 描述 */
        @Size(max = 200)
        @Schema(description = "描述")
        String remark
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysConfig实体
     */
    public SysConfig toEntity(SysConfig existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setModule(this.module());
        existingEntity.setGroup(this.group());
        existingEntity.setCode(this.code());
        existingEntity.setValue(this.value());
        existingEntity.setRemark(this.remark());
        return existingEntity;
    }
}