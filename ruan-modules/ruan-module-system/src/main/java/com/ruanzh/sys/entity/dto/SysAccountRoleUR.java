package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysAccountRoleUR 用户角色关联更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountRoleUR(
        /* ID */
        @NotNull
        @Schema(description = "ID")
        Long id,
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