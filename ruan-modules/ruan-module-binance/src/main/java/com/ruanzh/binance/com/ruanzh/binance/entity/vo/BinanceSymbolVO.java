package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * BinanceSymbolVO 交易对信息视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceSymbolVO 交易对信息视图对象")
public record BinanceSymbolVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* 交易对符号,如BTCUSDT */
    @Schema(description = "交易对符号,如BTCUSDT")
    String symbol,
    /* 基础资产,如BTC */
    @Schema(description = "基础资产,如BTC")
    String baseAsset,
    /* 计价资产,如USDT */
    @Schema(description = "计价资产,如USDT")
    String quoteAsset,
    /* 交易对状态(TRADING,BREAK等) */
    @Schema(description = "交易对状态(TRADING,BREAK等)")
    String status,
    /* 是否启用监控 */
    @Schema(description = "是否启用监控")
    Integer isActive
) {
}