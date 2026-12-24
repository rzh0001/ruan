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
 * 统一工作项实体（表 {@code pm_task}，Epic/Story/Task/Bug/Subtask 单表，{@code type} 区分）。
 *
 * <p>{@code status} 存状态 code，指向 {@code pm_task_state.code}（全局模板+项目可覆盖，
 * 状态可自由编辑、无流程规则）；{@code num} 由 {@code pm_project.num_seq} 事务计数器分配；
 * 层级用自引用 {@code parent_id}。</p>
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
@Schema(description = "统一工作项")
@Table("pm_task")
public class PmTask extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（冗余，用于项目维度数据权限）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 项目内序号，与 key 组成 PROJ-123。 */
    @Schema(description = "项目内序号")
    private Integer num;

    /** 类型：epic|story|task|bug|subtask。 */
    @Schema(description = "类型：epic|story|task|bug|subtask")
    private String type;

    /** 任务标题。 */
    @Schema(description = "任务标题")
    private String title;

    /** 结构化描述（JSON/Markdown）。 */
    @Schema(description = "结构化描述")
    private String description;

    /** 状态 code（指向 pm_task_state.code，可自由编辑、无流程规则）。 */
    @Schema(description = "状态code")
    private String status;

    /** 优先级：1最高 2高 3中 4低 5最低。 */
    @Schema(description = "优先级：1最高 2高 3中 4低 5最低")
    private Integer priority;

    /** 当前执行人（actor：人或 agent）。 */
    @Schema(description = "当前执行人")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID assigneeId;

    /** 创建人/报告人。 */
    @Schema(description = "报告人")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID reporterId;

    /** 父工作项（层级）。 */
    @Schema(description = "父工作项")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID parentId;

    /** 所属计划（排期）。 */
    @Schema(description = "所属计划")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID planId;

    /** 估点/工时。 */
    @Schema(description = "估点/工时")
    private Integer estimate;
}
