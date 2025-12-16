package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceOrderVO 订单视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceOrderVO 订单视图对象")
public record BinanceOrderVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* Binance账户ID */
    @Schema(description = "Binance账户ID")
    Long accountId,
    /* 交易对符号 */
    @Schema(description = "交易对符号")
    String symbol,
    /* Binance订单ID */
    @Schema(description = "Binance订单ID")
    Long orderId,
    /* 客户端订单ID */
    @Schema(description = "客户端订单ID")
    String clientOrderId,
    /* 订单价格 */
    @Schema(description = "订单价格")
    BigDecimal price,
    /* 原始下单数量 */
    @Schema(description = "原始下单数量")
    BigDecimal origQty,
    /* 已成交数量 */
    @Schema(description = "已成交数量")
    BigDecimal executedQty,
    /* 累计成交金额 */
    @Schema(description = "累计成交金额")
    BigDecimal cumulativeQuoteQty,
    /* 订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等) */
    @Schema(description = "订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)")
    String status,
    /* 有效方式(GTC,IOC,FOK) */
    @Schema(description = "有效方式(GTC,IOC,FOK)")
    String timeInForce,
    /* 订单类型(LIMIT,MARKET,STOP_LOSS等) */
    @Schema(description = "订单类型(LIMIT,MARKET,STOP_LOSS等)")
    String type,
    /* 订单方向(BUY,SELL) */
    @Schema(description = "订单方向(BUY,SELL)")
    String side,
    /* 止损价格 */
    @Schema(description = "止损价格")
    BigDecimal stopPrice,
    /* 冰山订单数量 */
    @Schema(description = "冰山订单数量")
    BigDecimal icebergQty,
    /* 订单创建时间 */
    @Schema(description = "订单创建时间")
    LocalDateTime orderTime,
    /* 订单更新时间 */
    @Schema(description = "订单更新时间")
    LocalDateTime updateTime,
    /* 订单是否有效 */
    @Schema(description = "订单是否有效")
    Integer isWorking,
    /* 原始下单金额(市价单) */
    @Schema(description = "原始下单金额(市价单)")
    BigDecimal origQuoteOrderQty,
    /* OCO订单列表ID(-1表示非OCO) */
    @Schema(description = "OCO订单列表ID(-1表示非OCO)")
    Long orderListId
) {
}