package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.orm.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;

/**
 * 菜单表 实体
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
@Schema(description = "菜单表")
@Table("sys_menu")
public class SysMenu extends BaseEntity {

    /**
     * 菜单ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "菜单ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 归属应用ID
     */
    @Schema(description = "归属应用ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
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
     * 父菜单ID:0表示顶级菜单
     */
    @Schema(description = "父菜单ID:0表示顶级菜单")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID parentId;

    /**
     * 菜单类型：1目录，2菜单，3按钮
     */
    @Schema(description = "菜单类型：1目录，2菜单，3按钮")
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
     * 是否隐藏：1隐藏，0显示
     */
    @Schema(description = "是否隐藏：1隐藏，0显示")
    private Integer isHidden;

    /**
     * 是否缓存：1缓存，0不缓存
     */
    @Schema(description = "是否缓存：1缓存，0不缓存")
    private Integer isCache;

    /**
     * 是否固定：1固定，0不固定
     */
    @Schema(description = "是否固定：1固定，0不固定")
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



}
