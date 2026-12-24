package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * 申请加入项目请求体（{@code POST /api/pm/project/{projectId}/join-requests}）。
 *
 * <p>固定 {@code type=apply}、{@code account_id=当前登录账户}（不接受入参指定账户/类型/角色）；
 * 同一 account+project 仅允许一条 pending（已有待处理记录 → 409）。</p>
 *
 * @param message 申请理由（可空）
 * @author ruanzh
 * @since 1.0
 */
public record PmJoinRequestCreateDto(
        @Size(max = 500, message = "申请理由长度不能超过 500")
        @Schema(description = "申请理由")
        String message) {
}
