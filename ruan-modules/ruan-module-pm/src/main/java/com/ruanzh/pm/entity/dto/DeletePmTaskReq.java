package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 删除任务请求体（{@code DELETE /api/pm/task/{id}}，项目域 {@code pm:task:delete}）。
 *
 * <p>逻辑删（{@code deleted=1, delete_time=毫秒}），活动流保留；子任务不级联删（需显式处理）。</p>
 *
 * @param version 乐观锁版本（必填）
 * @author ruanzh
 * @since 1.0
 */
public record DeletePmTaskReq(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version) {
}
