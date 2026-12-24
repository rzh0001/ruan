package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 修改 Bad Case 请求体（{@code PUT /api/pm/bad-case/{id}}，项目域 {@code pm:badcase:update}）。
 *
 * <p>可改 {@code content/lesson/source/category/status}（{@code projectId/taskId/activityId/standardId} 不可改）；
 * {@code version} 必填乐观锁版本（命中 0 行 → 409「数据已被其他用户修改，请刷新后重试」）。</p>
 *
 * @param version  乐观锁版本（必填）
 * @param content  哪里犯错了（现象/错误描述，必填）
 * @param lesson   正确做法/应检查项（可空；未传即置空）
 * @param source   来源端：frontend|backend|client|docs|test|other（必填）
 * @param category 分类 code（可空；未传即置空）
 * @param status   处理状态：open|processed|checklist（可空，不传保持原值）
 * @author ruanzh
 * @since 1.0
 */
public record PmBadCaseUpdateDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
        @NotBlank(message = "Bad Case 内容不能为空")
        @Size(max = 5000, message = "Bad Case 内容长度不能超过 5000")
        @Schema(description = "哪里犯错了（现象/错误描述）")
        String content,
        @Size(max = 5000, message = "Bad Case 经验长度不能超过 5000")
        @Schema(description = "正确做法/应检查项（未传即置空）")
        String lesson,
        @NotBlank(message = "来源端不能为空")
        @Pattern(regexp = PmStatus.BADCASE_SOURCE_REGEX,
                message = "来源端只能是 frontend、backend、client、docs、test 或 other")
        @Schema(description = "来源端：frontend|backend|client|docs|test|other（必填）")
        String source,
        @Pattern(regexp = PmStatus.BADCASE_CATEGORY_REGEX,
                message = "分类只能是 requirement、implementation、test_gap、edge_case、convention 或 other")
        @Schema(description = "分类code（未传即置空）")
        String category,
        @Pattern(regexp = PmStatus.BADCASE_STATUS_REGEX,
                message = "状态只能是 open、processed 或 checklist")
        @Schema(description = "处理状态：open|processed|checklist（不传保持原值）")
        String status) {
}
