package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 移出项目成员请求体（{@code DELETE /api/pm/project/{projectId}/members/{memberId}}，项目域
 * {@code pm:member:remove}）。
 *
 * @param version 乐观锁版本（必填；逻辑删也带 version 防并发覆盖）
 * @author ruanzh
 * @since 1.0
 */
public record DeletePmProjectMemberReq(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version) {
}
