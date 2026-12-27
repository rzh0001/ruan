package com.ruanzh.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * 带乐观锁版本号的通知写操作请求（可选 JSON body；也支持 query 参数 version）。
 *
 * @param version 乐观锁版本号
 * @author ruanzh
 * @since 1.0
 */
public record NotificationVersionDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本号")
        Long version) {
}
