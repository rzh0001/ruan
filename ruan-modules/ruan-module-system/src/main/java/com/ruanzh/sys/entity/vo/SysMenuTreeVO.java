package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

/**
 * SysMenuTreeVO 菜单表树形视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Schema(description = "SysMenuTreeVO 菜单表树形视图对象")
public class SysMenuTreeVO {

    /**
     * 菜单ID
     */
    @Schema(description = "菜单ID")
    private UUID id;

    /**
     * 归属应用ID
     */
    @Schema(description = "归属应用ID")
    private UUID appId;

    /**
     * 菜单名称
     */
    @Schema(description = "菜单名称")
    private String menuName;

    /**
     * 菜单编码
     */
    @Schema(description = "菜单编码")
    private String menuCode;

    /**
     * 父菜单ID
     */
    @Schema(description = "父菜单ID")
    private UUID parentId;

    /**
     * 父菜单名称
     */
    @Schema(description = "父菜单名称")
    private String parentName;

    /**
     * 菜单类型
     */
    @Schema(description = "菜单类型")
    private Integer menuType;

    /**
     * 路由路径
     */
    @Schema(description = "路由路径")
    private String path;

    /**
     * 组件路径
     */
    @Schema(description = "组件路径")
    private String component;

    /**
     * 重定向路径
     */
    @Schema(description = "重定向路径")
    private String redirect;

    /**
     * 图标
     */
    @Schema(description = "图标")
    private String icon;

    /**
     * 菜单标题
     */
    @Schema(description = "菜单标题")
    private String title;

    /**
     * 是否隐藏
     */
    @Schema(description = "是否隐藏")
    private Integer isHidden;

    /**
     * 是否缓存
     */
    @Schema(description = "是否缓存")
    private Integer isCache;

    /**
     * 是否固定
     */
    @Schema(description = "是否固定")
    private Integer isAffix;

    /**
     * 权限标识
     */
    @Schema(description = "权限标识")
    private String permissionCode;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 状态
     */
    @Schema(description = "状态")
    private Integer status;

    /**
     * 子节点列表
     */
    @Schema(description = "子节点列表")
    private List<SysMenuTreeVO> children;
}
