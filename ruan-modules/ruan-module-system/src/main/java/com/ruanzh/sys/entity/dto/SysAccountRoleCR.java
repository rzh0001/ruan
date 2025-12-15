package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysAccountRoleCR 用户角色关联创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountRoleCR(
        /* 用户ID */
        @NotNull
        @Schema(description = "用户ID")
        Long accountId,
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long roleId
) {
}