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
 * 角色权限关联表 实体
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
@Schema(description = "角色权限关联表")
@Table("sys_role_permission")
public class SysRolePermission extends BaseEntity {

    /**
     * ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 角色ID
     */
    @Schema(description = "角色ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID roleId;

    /**
     * 权限ID
     */
    @Schema(description = "权限ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID permissionId;

}