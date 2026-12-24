package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Bad Case 记录视图对象（{@code pm_bad_case}，响应不暴露 deleted/delete_time）。
 *
 * @param id         记录 ID（UUID v7）
 * @param projectId  所属项目
 * @param taskId     关联任务（必填）
 * @param activityId 关联活动（哪次参与，可空）
 * @param content    哪里犯错了（现象/错误描述）
 * @param lesson     正确做法/应检查项（沉淀结论）
 * @param source     来源端：frontend|backend|client|docs|test|other
 * @param category   分类 code（可空）
 * @param status     处理状态：open|processed|checklist
 * @param standardId 关联验收标准（可空）
 * @param actorType  记录者身份：user|agent（可空）
 * @param created    创建时间
 * @param createdBy  创建人
 * @param updated    更新时间
 * @param updatedBy  更新人
 * @param version    乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "Bad Case 记录视图对象")
public record PmBadCaseVO(
        @Schema(description = "记录ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "关联任务") UUID taskId,
        @Schema(description = "关联活动") UUID activityId,
        @Schema(description = "哪里犯错了（现象/错误描述）") String content,
        @Schema(description = "正确做法/应检查项") String lesson,
        @Schema(description = "来源端：frontend|backend|client|docs|test|other") String source,
        @Schema(description = "分类code") String category,
        @Schema(description = "处理状态：open|processed|checklist") String status,
        @Schema(description = "关联验收标准") UUID standardId,
        @Schema(description = "记录者身份：user|agent") String actorType,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
