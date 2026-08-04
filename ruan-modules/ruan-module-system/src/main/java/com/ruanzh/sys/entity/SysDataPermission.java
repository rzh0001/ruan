package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 数据权限表 实体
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
@Schema(description = "数据权限表")
@Table("sys_data_permission")
public class SysDataPermission extends BaseEntity {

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
     * 数据类型（如：order, task等）
     */
    @Schema(description = "数据类型（如：order, task等）")
    private String dataType;

    /**
     * 数据ID
     */
    @Schema(description = "数据ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID dataId;

    /**
     * 权限类型：1查看，2编辑，3删除
     */
    @Schema(description = "权限类型：1查看，2编辑，3删除")
    private Integer permissionType;

    /**
     * 分配人ID
     */
    @Schema(description = "分配人ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID assignedBy;

    /**
     * 分配时间
     */
    @Schema(description = "分配时间")
    private LocalDateTime assignedTime;

    /**
     * 过期时间
     */
    @Schema(description = "过期时间")
    private LocalDateTime expireTime;

    /**
     * 状态：1有效，0无效
     */
    @Schema(description = "状态：1有效，0无效")
    private Integer status;

}