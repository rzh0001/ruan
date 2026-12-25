package com.ruanzh.user.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 修改 API Key 允许的接口权限码请求。
 *
 * @param allowedPermissionCodes 允许的三段式接口权限码列表（空列表表示不允许任何接口）
 * @author ruanzh
 * @since 1.0
 */
public record UserApiKeyScopesDto(
        @NotNull
        @Schema(description = "允许的三段式接口权限码列表（⊆ 账户实际可达码）")
        List<String> allowedPermissionCodes) {
}
