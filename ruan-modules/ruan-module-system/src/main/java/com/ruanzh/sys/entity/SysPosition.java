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
 * 职位表 实体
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
@Schema(description = "职位表")
@Table("sys_position")
public class SysPosition extends BaseEntity {

    /**
     * 职位ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "职位ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 职位名称
     */
    @Schema(description = "职位名称")
    private String positionName;

    /**
     * 职位编码
     */
    @Schema(description = "职位编码")
    private String positionCode;

    /**
     * 职位级别，数字越大级别越高
     */
    @Schema(description = "职位级别，数字越大级别越高")
    private Integer positionLevel;

    /**
     * 职位归属部门ID（方案B：职位归属部门）
     */
    @Schema(description = "职位归属部门ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID deptId;

    /**
     * 职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定
     */
    @Schema(description = "职位携带的数据权限范围")
    private Integer dataScope;

    /**
     * 职位描述
     */
    @Schema(description = "职位描述")
    private String description;

    /**
     * 状态：1正常，0停用
     */
    @Schema(description = "状态：1正常，0停用")
    private Integer status;

}
