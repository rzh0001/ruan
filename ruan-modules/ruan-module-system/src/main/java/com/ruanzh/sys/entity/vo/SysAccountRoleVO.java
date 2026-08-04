package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysAccountRoleVO 账户角色关联视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysAccountRoleVO 账户角色关联视图对象")
public record SysAccountRoleVO(
    /* ID */
    @Schema(description = "ID")
    UUID id,
    /* 账户ID */
    @Schema(description = "账户ID")
    UUID accountId,
    /* 角色ID */
    @Schema(description = "角色ID")
    UUID roleId) {
}