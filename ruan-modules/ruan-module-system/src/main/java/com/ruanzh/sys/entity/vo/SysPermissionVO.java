package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysPermissionVO 权限视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysPermissionVO 权限视图对象")
public record SysPermissionVO(
    /* 权限ID */
    @Schema(description = "权限ID")
    UUID id,
    /* 权限名称 */
    @Schema(description = "权限名称")
    String permissionName,
    /* 权限编码 */
    @Schema(description = "权限编码")
    String permissionCode,
    /* 权限类型：3接口权限 */
    @Schema(description = "权限类型：3接口权限")
    Integer permissionType,
    /* 资源URL */
    @Schema(description = "资源URL")
    String resourceUrl,
    /* 请求方法：GET,POST,PUT,DELETE等 */
    @Schema(description = "请求方法：GET,POST,PUT,DELETE等")
    String requestMethod,
    /* 权限描述 */
    @Schema(description = "权限描述")
    String description,
    /* 显示顺序 */
    @Schema(description = "显示顺序")
    Integer sortOrder,
    /* 状态：1正常，0停用 */
    @Schema(description = "状态：1正常，0停用")
    Integer status
) {
}