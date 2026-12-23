package com.ruanzh.user.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 修改 API Key scope 白名单请求。
 *
 * @param scopes 技术白名单 scope 列表（空列表表示不允许任何接口）
 * @author ruanzh
 * @since 1.0
 */
public record UserApiKeyScopesDto(
        @NotNull
        @Schema(description = "技术白名单 scope 列表")
        List<String> scopes) {
}
