package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * Bad Case 检索参数（{@code GET /api/pm/bad-case}）：按项目维度数据权限自动过滤（provider）；
 * 筛选项 {@code projectId/source/category/status} 均可空（全空=我参与项目的全部 bad case）。
 *
 * @param projectId 项目 ID（可空；传入时须为可见项目）
 * @param source    来源端：frontend|backend|client|docs|test|other
 * @param category  分类 code：requirement|implementation|test_gap|edge_case|convention|other
 * @param status    处理状态：open|processed|checklist（checklist=经验库带入）
 * @author ruanzh
 * @since 1.0
 */
public record PmBadCaseQueryDto(
        @Schema(description = "项目ID（可空）")
        UUID projectId,
        @Pattern(regexp = PmStatus.BADCASE_SOURCE_REGEX,
                message = "来源端只能是 frontend、backend、client、docs、test 或 other")
        @Schema(description = "来源端")
        String source,
        @Pattern(regexp = PmStatus.BADCASE_CATEGORY_REGEX,
                message = "分类只能是 requirement、implementation、test_gap、edge_case、convention 或 other")
        @Schema(description = "分类code")
        String category,
        @Pattern(regexp = PmStatus.BADCASE_STATUS_REGEX,
                message = "状态只能是 open、processed 或 checklist")
        @Schema(description = "处理状态：open|processed|checklist")
        String status) {
}
