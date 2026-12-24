package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 删除项目请求体（{@code DELETE /api/pm/project/{id}}，仅 owner）。
 *
 * @param version 乐观锁版本（必填；逻辑删也带 version 防并发覆盖）
 * @author ruanzh
 * @since 1.0
 */
public record DeletePmProjectReq(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version) {
}
