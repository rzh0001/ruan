package com.ruanzh.dev.entity.dto;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 保存配置请求DTO
 * 用于保存表配置和字段配置
 *
 * @author ruanzh
 * @since 1.0
 */
public record SaveConfigDto(
    /** 表配置 */
    @Schema(description = "表配置")
    @NotNull(message = "表配置不能为空")
    @Valid
    DevTableConfig config,
    
    /** 字段配置列表 */
    @Schema(description = "字段配置列表")
    @NotNull(message = "字段配置列表不能为空")
    @Valid
    List<DevColumnConfig> fieldConfigs
) {}