package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 测试案例视图对象（{@code pm_task_case}，响应不暴露 deleted/delete_time）。
 *
 * @param id         案例 ID（UUID v7）
 * @param projectId  所属项目
 * @param standardId 所属验收标准
 * @param content    测试案例描述
 * @param status     案例状态：pending|passed|failed
 * @param created    创建时间
 * @param createdBy  创建人
 * @param updated    更新时间
 * @param updatedBy  更新人
 * @param version    乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "测试案例视图对象")
public record PmTaskCaseVO(
        @Schema(description = "案例ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "所属验收标准") UUID standardId,
        @Schema(description = "测试案例描述") String content,
        @Schema(description = "案例状态：pending|passed|failed") String status,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
