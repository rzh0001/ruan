package com.ruanzh.user.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * API Key 创建请求（自管：归属当前登录账户，**不接受 accountId 入参**）。
 *
 * @param name      Key 名称/用途
 * @param allowedPermissionCodes 允许的三段式接口权限码列表（默认空集 = 不允许任何接口）
 * @param expiresAt 过期时间（NULL=永不过期）
 * @author ruanzh
 * @since 1.0
 */
public record UserApiKeyCreateDto(
        @NotBlank
        @Size(max = 100, message = "Key 名称长度不能超过 100")
        @Schema(description = "Key名称/用途")
        String name,
        @Schema(description = "允许的三段式接口权限码列表（⊆ 账户实际可达码）")
        List<String> allowedPermissionCodes,
        @Schema(description = "过期时间，NULL=永不过期")
        LocalDateTime expiresAt) {
}
