package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceKline;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * BinanceKlineUR K线数据更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceKline.class, reverseConvertGenerate = false)
public record BinanceKlineUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 交易对符号 */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "交易对符号")
        String symbol,
        /* K线周期(1m,5m,15m,1h,4h,1d等) */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "K线周期(1m,5m,15m,1h,4h,1d等)")
        String interval,
        /* 开盘时间(毫秒时间戳) */
        @NotNull
        @Schema(description = "开盘时间(毫秒时间戳)")
        Long openTime,
        /* 开盘价 */
        @Schema(description = "开盘价")
        BigDecimal openPrice,
        /* 最高价 */
        @Schema(description = "最高价")
        BigDecimal highPrice,
        /* 最低价 */
        @Schema(description = "最低价")
        BigDecimal lowPrice,
        /* 收盘价 */
        @Schema(description = "收盘价")
        BigDecimal closePrice,
        /* 成交量(基础资产) */
        @Schema(description = "成交量(基础资产)")
        BigDecimal volume,
        /* 收盘时间(毫秒时间戳) */
        @NotNull
        @Schema(description = "收盘时间(毫秒时间戳)")
        Long closeTime,
        /* 成交额(计价资产) */
        @Schema(description = "成交额(计价资产)")
        BigDecimal quoteVolume,
        /* 成交笔数 */
        @NotNull
        @Schema(description = "成交笔数")
        Integer tradeCount,
        /* 主动买入成交量(基础资产) */
        @Schema(description = "主动买入成交量(基础资产)")
        BigDecimal takerBuyBaseVolume,
        /* 主动买入成交额(计价资产) */
        @Schema(description = "主动买入成交额(计价资产)")
        BigDecimal takerBuyQuoteVolume
) {
}