package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 验收标准视图对象（{@code pm_task_standard}，含其下挂的测试案例 {@code cases}；不暴露 deleted/delete_time）。
 *
 * @param id        验收标准 ID（UUID v7）
 * @param projectId 所属项目
 * @param taskId    所属任务
 * @param content   验收条件描述
 * @param status    验收状态：pending|passed|failed
 * @param cases     测试案例列表
 * @param created   创建时间
 * @param createdBy 创建人
 * @param updated   更新时间
 * @param updatedBy 更新人
 * @param version   乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "验收标准视图对象（含测试案例）")
public record PmTaskStandardVO(
        @Schema(description = "验收标准ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "所属任务") UUID taskId,
        @Schema(description = "验收条件描述") String content,
        @Schema(description = "验收状态：pending|passed|failed") String status,
        @Schema(description = "测试案例列表") List<PmTaskCaseVO> cases,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
