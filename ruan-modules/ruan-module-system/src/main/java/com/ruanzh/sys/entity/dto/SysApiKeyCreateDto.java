package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * API Key 创建请求。
 *
 * @param accountId 绑定的 sys_account.id（必须存在且状态正常）
 * @param name      Key 名称/用途
 * @param scopes    技术白名单 scope 列表（默认空）
 * @param expiresAt 过期时间（NULL=永不过期）
 * @author ruanzh
 * @since 1.0
 */
public record SysApiKeyCreateDto(
        @NotNull
        @Schema(description = "绑定的账户ID")
        UUID accountId,
        @NotBlank
        @Size(max = 100, message = "Key 名称长度不能超过 100")
        @Schema(description = "Key名称/用途")
        String name,
        @Schema(description = "技术白名单 scope 列表")
        List<String> scopes,
        @Schema(description = "过期时间，NULL=永不过期")
        LocalDateTime expiresAt) {
}
