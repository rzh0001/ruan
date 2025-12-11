package com.ruanzh.sys.entity.dto;

import com.ruanzh.sys.entity.SysMenu;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * MenuUR 系统菜单更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = SysMenu.class, reverseConvertGenerate = false)
public record MenuUR(
        /* 主键ID */
        @NotNull
        @Schema(description = "主键ID")
        Long id,
        /* 父菜单ID (0表示根菜单) */
        @NotNull
        @Schema(description = "父菜单ID (0表示根菜单)")
        Long parentId,
        /* 菜单类型 (1=菜单 2=按钮) */
        @NotNull
        @Schema(description = "菜单类型 (1=菜单 2=按钮)")
        Integer menuType,
        /* 菜单名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "菜单名称")
        String menuName,
        /* 权限标识 (如: user:add) */
        @Size(max = 100)
        @Schema(description = "权限标识 (如: user:add)")
        String permission,
        /* 路由地址 (如: /dashboard) */
        @Size(max = 200)
        @Schema(description = "路由地址 (如: /dashboard)")
        String path,
        /* 组件路径 (如: /system/user) */
        @Size(max = 200)
        @Schema(description = "组件路径 (如: /system/user)")
        String componentPath,
        /* 菜单图标 (如: ri:user-line) */
        @Size(max = 100)
        @Schema(description = "菜单图标 (如: ri:user-line)")
        String icon,
        /* 菜单排序 (数字越小越靠前) */
        @NotNull
        @Schema(description = "菜单排序 (数字越小越靠前)")
        Integer sortOrder,
        /* 外部链接地址 */
        @Size(max = 500)
        @Schema(description = "外部链接地址")
        String externalLink,
        /* 激活路径 (重定向路径) */
        @Size(max = 200)
        @Schema(description = "激活路径 (重定向路径)")
        String redirectPath,
        /* 文本徽章 (如: New, Hot) */
        @Size(max = 50)
        @Schema(description = "文本徽章 (如: New, Hot)")
        String badgeText,
        /* 是否启用 (0=禁用 1=启用) */
        @NotNull
        @Schema(description = "是否启用 (0=禁用 1=启用)")
        Integer isEnabled,
        /* 页面缓存 (0=不缓存 1=缓存) */
        @NotNull
        @Schema(description = "页面缓存 (0=不缓存 1=缓存)")
        Integer pageCache,
        /* 隐藏菜单 (0=显示 1=隐藏) */
        @NotNull
        @Schema(description = "隐藏菜单 (0=显示 1=隐藏)")
        Integer isHidden,
        /* 是否内嵌 (0=外部 1=内嵌) */
        @NotNull
        @Schema(description = "是否内嵌 (0=外部 1=内嵌)")
        Integer isInternal,
        /* 显示微章 (0=不显示 1=显示) */
        @NotNull
        @Schema(description = "显示微章 (0=不显示 1=显示)")
        Integer showBreadcrumb,
        /* 固定标签 (0=不固定 1=固定) */
        @NotNull
        @Schema(description = "固定标签 (0=不固定 1=固定)")
        Integer fixedTab,
        /* 标签隐藏 (0=显示 1=隐藏) */
        @NotNull
        @Schema(description = "标签隐藏 (0=显示 1=隐藏)")
        Integer hideBreadcrumb,
        /* 全屏页面 (0=否 1=是) */
        @NotNull
        @Schema(description = "全屏页面 (0=否 1=是)")
        Integer fullscreen,
        /* 角色权限 (多个用逗号分隔) */
        @Size(max = 500)
        @Schema(description = "角色权限 (多个用逗号分隔)")
        String roleCodes
) {
}