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
 * 角色菜单关联表 实体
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
@Schema(description = "角色菜单关联表")
@Table("sys_role_menu")
public class SysRoleMenu extends BaseEntity {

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
     * 菜单ID
     */
    @Schema(description = "菜单ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID menuId;

}