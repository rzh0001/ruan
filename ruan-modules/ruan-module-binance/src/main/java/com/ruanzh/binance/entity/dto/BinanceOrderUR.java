package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceOrder;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.lang.Boolean;

/**
 * BinanceOrderUR 订单更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceOrder.class, reverseConvertGenerate = false)
public record BinanceOrderUR(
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
        /* Binance订单ID */
        @NotNull
        @Schema(description = "Binance订单ID")
        Long orderId,
        /* 客户端订单ID */
        @Size(max = 50)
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
        @NotBlank
        @Size(max = 20)
        @Schema(description = "订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)")
        String status,
        /* 有效方式(GTC,IOC,FOK) */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "有效方式(GTC,IOC,FOK)")
        String timeInForce,
        /* 订单类型(LIMIT,MARKET,STOP_LOSS等) */
        @NotBlank
        @Size(max = 30)
        @Schema(description = "订单类型(LIMIT,MARKET,STOP_LOSS等)")
        String type,
        /* 订单方向(BUY,SELL) */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "订单方向(BUY,SELL)")
        String side,
        /* 止损价格 */
        @Schema(description = "止损价格")
        BigDecimal stopPrice,
        /* 冰山订单数量 */
        @Schema(description = "冰山订单数量")
        BigDecimal icebergQty,
        /* 订单创建时间(毫秒时间戳) */
        @NotNull
        @Schema(description = "订单创建时间(毫秒时间戳)")
        Long orderTime,
        /* 订单更新时间(毫秒时间戳) */
        @NotNull
        @Schema(description = "订单更新时间(毫秒时间戳)")
        Long updateTime,
        /* 订单是否有效 */
        @Schema(description = "订单是否有效")
        Boolean isWorking,
        /* 原始下单金额(市价单) */
        @Schema(description = "原始下单金额(市价单)")
        BigDecimal origQuoteOrderQty,
        /* OCO订单列表ID(-1表示非OCO) */
        @Schema(description = "OCO订单列表ID(-1表示非OCO)")
        Long orderListId
) {
}