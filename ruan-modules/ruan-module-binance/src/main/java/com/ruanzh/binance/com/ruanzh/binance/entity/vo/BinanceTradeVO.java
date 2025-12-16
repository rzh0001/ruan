package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceTradeVO 成交记录视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceTradeVO 成交记录视图对象")
public record BinanceTradeVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* Binance账户ID */
    @Schema(description = "Binance账户ID")
    Long accountId,
    /* 交易对符号 */
    @Schema(description = "交易对符号")
    String symbol,
    /* Binance成交ID */
    @Schema(description = "Binance成交ID")
    Long tradeId,
    /* 订单ID */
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
    @Schema(description = "手续费资产")
    String commissionAsset,
    /* 成交时间 */
    @Schema(description = "成交时间")
    LocalDateTime tradeTime,
    /* 是否为买方 */
    @Schema(description = "是否为买方")
    Integer isBuyer,
    /* 是否为挂单方 */
    @Schema(description = "是否为挂单方")
    Integer isMaker,
    /* 是否为最优匹配 */
    @Schema(description = "是否为最优匹配")
    Integer isBestMatch
) {
}