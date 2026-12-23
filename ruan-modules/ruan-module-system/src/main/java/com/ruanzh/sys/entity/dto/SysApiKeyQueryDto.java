package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * API Key 列表查询条件（列表仅返回公开元数据，不含 secret）。
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysApiKeyQueryDto(
        @Schema(description = "绑定账户ID过滤")
        UUID accountId,
        @Schema(description = "Key 名称（模糊匹配）")
        @Size(max = 100, message = "Key 名称长度不能超过 100")
        String name,
        @Schema(description = "页码，从 1 开始")
        @Min(value = 1, message = "页码必须从 1 开始")
        Integer pageNum,
        @Schema(description = "每页条数，最大 200")
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 200, message = "每页条数最大为 200")
        Integer pageSize) {
}
