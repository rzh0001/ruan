package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * SysAccountQueryDto 用户查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountQueryDto(
        /* 登录账号 */
        @Size(max = 64)
        @Schema(description = "登录账号")
        String loginName,
        /* 昵称 */
        @Size(max = 128)
        @Schema(description = "昵称")
        String nickname,
        /* 真实姓名 */
        @Size(max = 50)
        @Schema(description = "真实姓名")
        String realName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}