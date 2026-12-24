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

import java.util.UUID;

/**
 * 任务状态字典实体（表 {@code pm_task_state}，全局模板 + 项目可覆盖）。
 *
 * <p>{@code project_id IS NULL} 为全局模板行（11 个预设阶段态）；非 NULL 为项目覆盖/新增行；
 * 同名 code 项目覆盖行替换全局模板，删除覆盖行回退全局；{@code category} 仅语义分类
 * （todo/active/done），不驱动流程规则。</p>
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
@Schema(description = "任务状态字典")
@Table("pm_task_state")
public class PmTaskState extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** NULL=全局模板；非 NULL=项目覆盖/新增。 */
    @Schema(description = "所属项目：NULL=全局模板")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 状态 code，如 backlog/todo/designing/.../closed。 */
    @Schema(description = "状态code")
    private String code;

    /** 显示名。 */
    @Schema(description = "显示名")
    private String name;

    /** 显示色。 */
    @Schema(description = "显示色")
    private String color;

    /** 语义分类：todo|active|done（不驱动流程规则）。 */
    @Schema(description = "语义分类：todo|active|done")
    private String category;

    /** 显示顺序。 */
    @Schema(description = "显示顺序")
    private Integer sortOrder;
}
