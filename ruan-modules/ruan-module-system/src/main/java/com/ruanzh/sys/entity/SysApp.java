package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.orm.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.UUID;

/**
 * 应用元数据实体。
 *
 * <p>应用只描述菜单归属与路由前缀，不承载任何权限字段；
 * 应用列表展示全部启用应用，菜单可见性由 sys_role_menu 与 sys_permission 推导。</p>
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
@Schema(description = "应用元数据")
@Table("sys_app")
public class SysApp extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "应用ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    @Schema(description = "应用编码")
    private String appCode;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "路径前缀")
    private String basePath;

    @Schema(description = "默认落地页")
    private String defaultPath;

    @Schema(description = "显示顺序")
    private Integer sortOrder;

    @Schema(description = "状态：1启用，0停用")
    private Integer status;
}
