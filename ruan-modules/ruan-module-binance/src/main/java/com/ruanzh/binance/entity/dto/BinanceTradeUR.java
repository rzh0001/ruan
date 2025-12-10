package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceTrade;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceTradeUR 成交记录更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceTrade.class, reverseConvertGenerate = false)
public record BinanceTradeUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* Binance账户ID */
        @NotNull
        @Schema(description = "Binance账户ID")
        Long accountId,
        /* 交易对符号 */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "交易对符号")
        String symbol,
        /* Binance成交ID */
        @NotNull
        @Schema(description = "Binance成交ID")
        Long tradeId,
        /* 订单ID */
        @NotNull
        @Schema(description = "订单ID")
        Long orderId,
        /* 成交价格 */
        @Schema(description = "成交价格")
        BigDecimal price,
        /* 成交数量 */
        @Schema(description = "成交数量")
        BigDecimal qty,
        /* 成交金额 */
        @Schema(description = "成交金额")
        BigDecimal quoteQty,
        /* 手续费 */
        @Schema(description = "手续费")
        BigDecimal commission,
        /* 手续费资产 */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "手续费资产")
        String commissionAsset,
        /* 成交时间 */
        @Schema(description = "成交时间")
        LocalDateTime tradeTime,
        /* 是否为买方 */
        @NotNull
        @Schema(description = "是否为买方")
        Integer isBuyer,
        /* 是否为挂单方 */
        @NotNull
        @Schema(description = "是否为挂单方")
        Integer isMaker,
        /* 是否为最优匹配 */
        @Schema(description = "是否为最优匹配")
        Integer isBestMatch
) {
}