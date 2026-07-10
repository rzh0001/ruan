package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysAccountRole;


/**
 * SysAccountRoleUpdateDto 账户角色关联更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountRoleUpdateDto(
        /* ID */
        @NotNull
        @Schema(description = "ID")
        Long id,
        /* 账户ID */
        @NotNull
        @Schema(description = "账户ID")
        Long accountId,
        /* 角色ID */
        @NotNull
        @Schema(description = "角色ID")
        Long roleId
) {
    public SysAccountRole toEntity() {
        SysAccountRole entity = new SysAccountRole();
        entity.setId(id());
        entity.setAccountId(accountId());
        entity.setRoleId(roleId());
        return entity;
    }
}