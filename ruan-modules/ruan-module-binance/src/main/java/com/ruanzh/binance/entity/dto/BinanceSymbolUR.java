package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceSymbol;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.lang.Boolean;

/**
 * BinanceSymbolUR 交易对信息更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceSymbol.class, reverseConvertGenerate = false)
public record BinanceSymbolUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 交易对符号,如BTCUSDT */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "交易对符号,如BTCUSDT")
        String symbol,
        /* 基础资产,如BTC */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "基础资产,如BTC")
        String baseAsset,
        /* 计价资产,如USDT */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "计价资产,如USDT")
        String quoteAsset,
        /* 交易对状态(TRADING,BREAK等) */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "交易对状态(TRADING,BREAK等)")
        String status,
        /* 是否启用监控 */
        @Schema(description = "是否启用监控")
        Boolean isActive
) {
}