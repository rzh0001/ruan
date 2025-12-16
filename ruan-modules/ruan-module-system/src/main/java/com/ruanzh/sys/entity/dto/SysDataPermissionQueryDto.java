package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * SysDataPermissionQueryDto 数据权限查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDataPermissionQueryDto(
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}