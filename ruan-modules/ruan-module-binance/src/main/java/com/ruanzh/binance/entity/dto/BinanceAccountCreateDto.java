package com.ruanzh.binance.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * BinanceAccountCreateDto Binance账户创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record BinanceAccountCreateDto(
        /* 账户名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "账户名称")
        String accountName,
        /* 绑定手机号 */
        @Size(max = 20)
        @Schema(description = "绑定手机号")
        String mobile,
        /* 绑定邮箱 */
        @Size(max = 100)
        @Schema(description = "绑定邮箱")
        String email,
        /* Binance API Key */
        @NotBlank
        @Size(max = 200)
        @Schema(description = "Binance API Key")
        String apiKey,
        /* Binance Secret Key(加密存储) */
        @NotBlank
        @Size(max = 200)
        @Schema(description = "Binance Secret Key(加密存储)")
        String secretKey,
        /* 是否启用 */
        @NotNull
        @Schema(description = "是否启用")
        Integer isActive,
        /* 备注 */
        @Size(max = 500)
        @Schema(description = "备注")
        String remark
) {
}