package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 权限表 实体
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
@Schema(description = "权限表")
@Table("sys_permission")
public class SysPermission extends BaseEntity {

    /**
     * 权限ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "权限ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 权限名称
     */
    @Schema(description = "权限名称")
    private String permissionName;

    /**
     * 权限编码
     */
    @Schema(description = "权限编码")
    private String permissionCode;

    /**
     * 权限类型：3接口权限
     */
    @Schema(description = "权限类型：3接口权限")
    private Integer permissionType;

    /**
     * 资源URL
     */
    @Schema(description = "资源URL")
    private String resourceUrl;

    /**
     * 请求方法：GET,POST,PUT,DELETE等
     */
    @Schema(description = "请求方法：GET,POST,PUT,DELETE等")
    private String requestMethod;

    /**
     * 权限描述
     */
    @Schema(description = "权限描述")
    private String description;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 状态：1正常，0停用
     */
    @Schema(description = "状态：1正常，0停用")
    private Integer status;

}