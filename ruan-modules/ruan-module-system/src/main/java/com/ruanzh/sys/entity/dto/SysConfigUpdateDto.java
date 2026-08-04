package com.ruanzh.sys.entity.dto;
import java.util.UUID;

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
        UUID id,
        /* 参数名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "参数名称")
        String configName,
        /* 参数键名 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "参数键名")
        String configKey,
        /* 参数键值 */
        @NotBlank
        @Size(max = 500)
        @Schema(description = "参数键值")
        String configValue,
        /* 备注 */
        @Size(max = 200)
        @Schema(description = "备注")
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
        existingEntity.setConfigName(this.configName());
        existingEntity.setConfigKey(this.configKey());
        existingEntity.setConfigValue(this.configValue());
        existingEntity.setRemark(this.remark());
        return existingEntity;
    }
}
