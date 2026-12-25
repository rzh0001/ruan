package com.ruanzh.user.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * API Key 创建 / 轮换响应：<b>唯一一次返回 secret 明文</b>（{@code sk_<随机>}）。
 *
 * <p>响应必须带 {@code Cache-Control: no-store}（见 controller），secret 禁止入日志/审计 params；
 * 库里只存 {@code secret_hash}，之后无法再次取回。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "API Key 创建/轮换响应（secret 仅此一次返回）")
public record UserApiKeyCreatedVO(
        @Schema(description = "主键")
        UUID id,
        @Schema(description = "绑定的账户ID")
        UUID accountId,
        @Schema(description = "Key名称/用途")
        String name,
        @Schema(description = "公开标识 pk_...")
        String key,
        @Schema(description = "secret 明文 sk_...（仅此一次返回，禁止落日志/审计）")
        String secret,
        @Schema(description = "允许的三段式接口权限码列表")
        List<String> allowedPermissionCodes,
        @Schema(description = "过期时间，NULL=永不过期")
        LocalDateTime expiresAt,
        @Schema(description = "创建时间")
        LocalDateTime created) {
}
