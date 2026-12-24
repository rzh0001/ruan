package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * 记录 Bad Case 请求体（{@code POST /api/pm/bad-case}，项目域 {@code pm:badcase:create}）。
 *
 * <p>{@code taskId} 必填（task_id NOT NULL）、{@code source} 必填；{@code status} 可空默认 {@code open}；
 * {@code actorType} 可空（缺省按认证方式推导：web 会话→user、API Key→agent）。</p>
 *
 * @param projectId  所属项目 ID（必填，用于项目域权限判权）
 * @param taskId     关联任务 ID（必填）
 * @param activityId 关联活动 ID（可空）
 * @param standardId 关联验收标准 ID（可空）
 * @param content    哪里犯错了（现象/错误描述，必填）
 * @param lesson     正确做法/应检查项（可空）
 * @param source     来源端：frontend|backend|client|docs|test|other（必填）
 * @param category   分类 code：requirement|implementation|test_gap|edge_case|convention|other（可空）
 * @param status     处理状态：open|processed|checklist（可空，默认 open）
 * @param actorType  记录者身份：user|agent（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmBadCaseCreateDto(
        @NotNull(message = "项目ID不能为空")
        @Schema(description = "所属项目ID")
        UUID projectId,
        @NotNull(message = "任务ID不能为空")
        @Schema(description = "关联任务ID（必填）")
        UUID taskId,
        @Schema(description = "关联活动ID")
        UUID activityId,
        @Schema(description = "关联验收标准ID")
        UUID standardId,
        @NotBlank(message = "Bad Case 内容不能为空")
        @Size(max = 5000, message = "Bad Case 内容长度不能超过 5000")
        @Schema(description = "哪里犯错了（现象/错误描述）")
        String content,
        @Size(max = 5000, message = "Bad Case 经验长度不能超过 5000")
        @Schema(description = "正确做法/应检查项")
        String lesson,
        @NotBlank(message = "来源端不能为空")
        @Pattern(regexp = PmStatus.BADCASE_SOURCE_REGEX,
                message = "来源端只能是 frontend、backend、client、docs、test 或 other")
        @Schema(description = "来源端：frontend|backend|client|docs|test|other（必填）")
        String source,
        @Pattern(regexp = PmStatus.BADCASE_CATEGORY_REGEX,
                message = "分类只能是 requirement、implementation、test_gap、edge_case、convention 或 other")
        @Schema(description = "分类code：requirement|implementation|test_gap|edge_case|convention|other")
        String category,
        @Pattern(regexp = PmStatus.BADCASE_STATUS_REGEX,
                message = "状态只能是 open、processed 或 checklist")
        @Schema(description = "处理状态：open|processed|checklist（默认 open）")
        String status,
        @Pattern(regexp = PmStatus.ACTOR_TYPE_REGEX, message = "记录者身份只能是 user 或 agent")
        @Schema(description = "记录者身份：user|agent")
        String actorType) {
}
