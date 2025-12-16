package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysAccountRoleCreateDto 账户角色关联创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountRoleCreateDto(
        /* 账户ID */
        @NotNull
        @Schema(description = "账户ID")
        Long accountId,
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long roleId
) {
}