package com.ruanzh.user.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * API Key 展示视图（列表 / 详情 / 创建 / 轮换响应共用）。
 *
 * <p><b>不含 secret_hash、不含 secret 明文</b>：secret 仅在创建/轮换响应里由
 * {@link UserApiKeyCreatedVO} 一次性返回，本类只展示公开标识（{@code key} 前缀即完整公开 key）
 * 与元数据。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "API Key 元数据视图（不含 secret）")
public record UserApiKeyVO(
        @Schema(description = "主键")
        UUID id,
        @Schema(description = "绑定的账户ID")
        UUID accountId,
        @Schema(description = "Key名称/用途")
        String name,
        @Schema(description = "公开标识 pk_...（公开，可进日志/审计）")
        String key,
        @Schema(description = "允许的三段式接口权限码列表")
        List<String> allowedPermissionCodes,
        @Schema(description = "最后使用时间")
        LocalDateTime lastUsedAt,
        @Schema(description = "过期时间，NULL=永不过期")
        LocalDateTime expiresAt,
        @Schema(description = "是否吊销：0=正常，1=已吊销")
        Integer revoked,
        @Schema(description = "创建时间")
        LocalDateTime created) {
}
