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
 * 账户角色关联表 实体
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
@Schema(description = "账户角色关联表")
@Table("sys_account_role")
public class SysAccountRole extends BaseEntity {

    /**
     * ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 账户ID
     */
    @Schema(description = "账户ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    /**
     * 角色ID
     */
    @Schema(description = "角色ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID roleId;

}