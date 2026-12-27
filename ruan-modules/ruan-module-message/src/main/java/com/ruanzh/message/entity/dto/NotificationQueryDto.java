package com.ruanzh.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 我的通知分页查询参数（不开放 recipientId，服务端强制取当前登录账户）。
 *
 * @param pageNum    页码（从 1 开始，默认 1）
 * @param pageSize   每页条数（默认 20，范围 1~100）
 * @param category   业务分类过滤（可空，≤32 字符）
 * @param readStatus 阅读状态（可空，0=未读，1=已读）
 * @author ruanzh
 * @since 1.0
 */
public record NotificationQueryDto(
        @Min(value = 1, message = "页码必须从 1 开始")
        @Schema(description = "页码（从 1 开始）")
        Integer pageNum,
        @Min(value = 1, message = "每页条数最小为 1")
        @Max(value = 100, message = "每页条数最大为 100")
        @Schema(description = "每页条数（默认 20，最大 100）")
        Integer pageSize,
        @Size(max = 32, message = "业务分类长度不能超过 32")
        @Schema(description = "业务分类过滤")
        String category,
        @Min(value = 0, message = "阅读状态只能是 0 或 1")
        @Max(value = 1, message = "阅读状态只能是 0 或 1")
        @Schema(description = "阅读状态：0=未读，1=已读")
        Integer readStatus) {
}
