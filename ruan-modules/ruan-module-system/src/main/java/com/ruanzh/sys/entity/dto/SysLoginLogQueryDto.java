package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * SysLoginLogQueryDto 登录日志查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysLoginLogQueryDto(
        /* 登录账号 */
        @Size(max = 64)
        @Schema(description = "登录账号")
        String loginName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}