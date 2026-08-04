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
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;

/**
 * 字典表 实体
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
@Schema(description = "字典表")
@Table("sys_dict")
public class SysDict extends BaseEntity {

    /**
     * 字典ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "字典ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 字典名称
     */
    @Schema(description = "字典名称")
    private String dictName;

    /**
     * 字典标识
     */
    @Schema(description = "字典标识")
    private String dictCode;

    /**
     * 字典描述
     */
    @Schema(description = "字典描述")
    private String description;

}
