package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 系统菜单表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "系统菜单表")
@Table("sys_menu")
public class SysMenu extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 父菜单ID (0表示根菜单)
     */
    @Schema(description = "父菜单ID (0表示根菜单)")
    private Long parentId;

    /**
     * 菜单类型 (1=菜单 2=按钮)
     */
    @Schema(description = "菜单类型 (1=菜单 2=按钮)")
    private Integer menuType;

    /**
     * 菜单名称
     */
    @Schema(description = "菜单名称")
    private String menuName;

    /**
     * 权限标识 (如: user:add)
     */
    @Schema(description = "权限标识 (如: user:add)")
    private String permission;

    /**
     * 路由地址 (如: /dashboard)
     */
    @Schema(description = "路由地址 (如: /dashboard)")
    private String path;

    /**
     * 组件路径 (如: /system/user)
     */
    @Schema(description = "组件路径 (如: /system/user)")
    private String componentPath;

    /**
     * 菜单图标 (如: ri:user-line)
     */
    @Schema(description = "菜单图标 (如: ri:user-line)")
    private String icon;

    /**
     * 菜单排序 (数字越小越靠前)
     */
    @Schema(description = "菜单排序 (数字越小越靠前)")
    private Integer sortOrder;

    /**
     * 外部链接地址
     */
    @Schema(description = "外部链接地址")
    private String externalLink;

    /**
     * 激活路径 (重定向路径)
     */
    @Schema(description = "激活路径 (重定向路径)")
    private String redirectPath;

    /**
     * 文本徽章 (如: New, Hot)
     */
    @Schema(description = "文本徽章 (如: New, Hot)")
    private String badgeText;

    /**
     * 是否启用 (0=禁用 1=启用)
     */
    @Schema(description = "是否启用 (0=禁用 1=启用)")
    private Integer isEnabled;

    /**
     * 页面缓存 (0=不缓存 1=缓存)
     */
    @Schema(description = "页面缓存 (0=不缓存 1=缓存)")
    private Integer pageCache;

    /**
     * 隐藏菜单 (0=显示 1=隐藏)
     */
    @Schema(description = "隐藏菜单 (0=显示 1=隐藏)")
    private Integer isHidden;

    /**
     * 是否内嵌 (0=外部 1=内嵌)
     */
    @Schema(description = "是否内嵌 (0=外部 1=内嵌)")
    private Integer isInternal;

    /**
     * 显示微章 (0=不显示 1=显示)
     */
    @Schema(description = "显示微章 (0=不显示 1=显示)")
    private Integer showBreadcrumb;

    /**
     * 固定标签 (0=不固定 1=固定)
     */
    @Schema(description = "固定标签 (0=不固定 1=固定)")
    private Integer fixedTab;

    /**
     * 标签隐藏 (0=显示 1=隐藏)
     */
    @Schema(description = "标签隐藏 (0=显示 1=隐藏)")
    private Integer hideBreadcrumb;

    /**
     * 全屏页面 (0=否 1=是)
     */
    @Schema(description = "全屏页面 (0=否 1=是)")
    private Integer fullscreen;

    /**
     * 角色权限 (多个用逗号分隔)
     */
    @Schema(description = "角色权限 (多个用逗号分隔)")
    private String roleCodes;

}
