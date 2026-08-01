package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import com.ruanzh.sys.entity.SysConfig;


/**
 * SysConfigCreateDto 系统配置创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysConfigCreateDto(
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
     * @return SysConfig实体
     */
    public SysConfig toEntity() {
        SysConfig entity = new SysConfig();
        entity.setConfigName(this.configName());
        entity.setConfigKey(this.configKey());
        entity.setConfigValue(this.configValue());
        entity.setRemark(this.remark());
        return entity;
    }
}
