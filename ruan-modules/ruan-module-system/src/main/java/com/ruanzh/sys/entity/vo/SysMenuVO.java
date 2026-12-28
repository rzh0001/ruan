package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysMenuVO 菜单表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysMenuVO 菜单表视图对象")
public record SysMenuVO(
        /* 菜单ID */
        @Schema(description = "菜单ID")
        UUID id,
        /* 归属应用ID */
        @Schema(description = "归属应用ID")
        UUID appId,
        /* 菜单名称 */
        @Schema(description = "菜单名称")
        String menuName,
        /* 菜单编码 */
        @Schema(description = "菜单编码")
        String menuCode,
        /* 父菜单ID，0表示顶级菜单 */
        @Schema(description = "父菜单ID，0表示顶级菜单")
        UUID parentId,
        /* 父菜单名称 */
        @Schema(description = "父菜单名称")
        String parentName,
        /* 菜单类型：1目录，2菜单，3按钮 */
        @Schema(description = "菜单类型：1目录，2菜单，3按钮")
        Integer menuType,
        /* 路由路径 */
        @Schema(description = "路由路径")
        String path,
        /* 组件路径 */
        @Schema(description = "组件路径")
        String component,
        /* 重定向路径 */
        @Schema(description = "重定向路径")
        String redirect,
        /* 图标 */
        @Schema(description = "图标")
        String icon,
        /* 菜单标题 */
        @Schema(description = "菜单标题")
        String title,
        /* 是否隐藏：1隐藏，0显示 */
        @Schema(description = "是否隐藏：1隐藏，0显示")
        Integer isHidden,
        /* 是否缓存：1缓存，0不缓存 */
        @Schema(description = "是否缓存：1缓存，0不缓存")
        Integer isCache,
        /* 是否固定：1固定，0不固定 */
        @Schema(description = "是否固定：1固定，0不固定")
        Integer isAffix,
        /* 权限标识 */
        @Schema(description = "权限标识")
        String permissionCode,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 创建时间 */
        @Schema(description = "创建时间")
        LocalDateTime created,
        /* 更新时间 */
        @Schema(description = "更新时间")
        LocalDateTime updated,
        /* 乐观锁版本 */
        @Schema(description = "乐观锁版本")
        Long version
) {
}
