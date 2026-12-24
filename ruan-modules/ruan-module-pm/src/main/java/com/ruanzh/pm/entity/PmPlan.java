package com.ruanzh.pm.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.util.UUID;

/**
 * 计划/排期实体（表 {@code pm_plan}，挂项目下）。
 *
 * <p>状态 {@code planned|active|closed}；冗余 {@code project_id} 用于项目维度数据权限。</p>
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
@Schema(description = "计划/排期")
@Table("pm_plan")
public class PmPlan extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 计划名称。 */
    @Schema(description = "计划名称")
    private String name;

    /** 计划目标。 */
    @Schema(description = "计划目标")
    private String goal;

    /** 计划开始。 */
    @Schema(description = "计划开始")
    private LocalDate startDate;

    /** 计划结束。 */
    @Schema(description = "计划结束")
    private LocalDate endDate;

    /** 状态：planned|active|closed。 */
    @Schema(description = "状态：planned|active|closed")
    private String status;
}
