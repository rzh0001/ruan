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
 * 统一活动流实体（表 {@code pm_task_activity}）。
 *
 * <p>评论 + 所有修改节点；{@code operation} 区分 {@code comment|attachment|edit|system}，
 * {@code metadata} 为 JSON 载荷（edit 记 {@code {field,from,to}}）；业务只追加，禁止修改/删除。
 * {@code session_id}/{@code model} 记录「这次参与」对应的 AI 会话与模型。</p>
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
@Schema(description = "统一活动流")
@Table("pm_task_activity")
public class PmTaskActivity extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（冗余，用于项目维度数据权限）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 所属任务。 */
    @Schema(description = "所属任务")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID taskId;

    /** 活动操作类型：comment|attachment|edit|system。 */
    @Schema(description = "活动操作类型：comment|attachment|edit|system")
    private String operation;

    /** 动作账户（sys_account.id，人或 agent）。 */
    @Schema(description = "动作账户")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID actorId;

    /** 动作身份类型：user|agent|system。 */
    @Schema(description = "动作身份类型：user|agent|system")
    private String actorType;

    /** 评论正文/变更描述。 */
    @Schema(description = "评论正文/变更描述")
    private String body;

    /** 结构化载荷（JSON）：edit 记 {field,from,to}。 */
    @Schema(description = "结构化载荷（JSON）")
    private String metadata;

    /** AI 会话 ID（外部工具会话，如 orca_session_id）。 */
    @Schema(description = "AI会话ID")
    private String sessionId;

    /** 执行所用模型。 */
    @Schema(description = "执行所用模型")
    private String model;
}
