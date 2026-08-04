package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysRoleVO 角色视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysRoleVO 角色视图对象")
public record SysRoleVO(
    /* 角色ID */
    @Schema(description = "角色ID")
    UUID id,
    /* 角色名称 */
    @Schema(description = "角色名称")
    String roleName,
    /* 角色编码 */
    @Schema(description = "角色编码")
    String roleCode,
    /* 角色描述 */
    @Schema(description = "角色描述")
    String description,
    /* 数据权限范围：1全部，2本部门及下级，3本部门，4仅本人 */
    @Schema(description = "数据权限范围：1全部，2本部门及下级，3本部门，4仅本人")
    Integer dataScope,
    /* 状态：1正常，0停用 */
    @Schema(description = "状态：1正常，0停用")
    Integer status,
    /* 显示顺序 */
    @Schema(description = "显示顺序")
    Integer sortOrder
) {
}