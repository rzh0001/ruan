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
 * Bad Case 记录实体（表 {@code pm_bad_case}，AI 执行过程中哪里犯错了，按项目汇总成经验库）。
 *
 * <p>{@code task_id} 非空、{@code source} 必填（frontend|backend|client|docs|test|other）；
 * {@code status=open|processed|checklist}（checklist 为已沉淀检查项，供 agent 带入）。</p>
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
@Schema(description = "Bad Case 记录")
@Table("pm_bad_case")
public class PmBadCase extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目（经验库按项目汇总）。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 关联任务。 */
    @Schema(description = "关联任务")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID taskId;

    /** 关联哪次参与/活动。 */
    @Schema(description = "关联活动")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID activityId;

    /** 哪里犯错了（现象/错误描述）。 */
    @Schema(description = "哪里犯错了（现象/错误描述）")
    private String content;

    /** 正确做法/应检查项（沉淀结论）。 */
    @Schema(description = "正确做法/应检查项")
    private String lesson;

    /** 来源端：frontend|backend|client|docs|test|other（必填）。 */
    @Schema(description = "来源端：frontend|backend|client|docs|test|other")
    private String source;

    /** 分类 code：requirement|implementation|test_gap|edge_case|convention|other。 */
    @Schema(description = "分类code")
    private String category;

    /** 处理状态：open|processed|checklist。 */
    @Schema(description = "处理状态：open|processed|checklist")
    private String status;

    /** 关联验收标准（可选）。 */
    @Schema(description = "关联验收标准")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID standardId;

    /** 记录者身份：user|agent。 */
    @Schema(description = "记录者身份：user|agent")
    private String actorType;
}
