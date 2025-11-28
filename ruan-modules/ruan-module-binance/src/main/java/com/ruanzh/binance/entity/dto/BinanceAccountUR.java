package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceAccount;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.lang.Boolean;

/**
 * BinanceAccountUR Binance账户更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceAccount.class, reverseConvertGenerate = false)
public record BinanceAccountUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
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
        @Schema(description = "是否启用")
        Boolean isActive,
        /* 备注 */
        @Size(max = 500)
        @Schema(description = "备注")
        String remark
) {
}