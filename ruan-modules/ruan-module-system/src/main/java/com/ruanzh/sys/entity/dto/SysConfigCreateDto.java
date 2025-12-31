package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysConfig;


/**
 * SysConfigCreateDto 系统配置创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysConfigCreateDto(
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
     * @return SysConfig实体
     */
    public SysConfig toEntity() {
        SysConfig entity = new SysConfig();
        entity.setModule(this.module());
        entity.setGroup(this.group());
        entity.setCode(this.code());
        entity.setValue(this.value());
        entity.setRemark(this.remark());
        return entity;
    }
}