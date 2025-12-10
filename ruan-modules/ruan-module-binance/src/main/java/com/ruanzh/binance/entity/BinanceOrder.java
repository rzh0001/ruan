package com.ruanzh.binance.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 订单表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "订单表")
@Table("binance_order")
public class BinanceOrder  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * Binance账户ID
     */
    @Schema(description = "Binance账户ID")
    private Long accountId;

    /**
     * 交易对符号
     */
    @Schema(description = "交易对符号")
    private String symbol;

    /**
     * Binance订单ID
     */
    @Schema(description = "Binance订单ID")
    private Long orderId;

    /**
     * 客户端订单ID
     */
    @Schema(description = "客户端订单ID")
    private String clientOrderId;

    /**
     * 订单价格
     */
    @Schema(description = "订单价格")
    private BigDecimal price;

    /**
     * 原始下单数量
     */
    @Schema(description = "原始下单数量")
    private BigDecimal origQty;

    /**
     * 已成交数量
     */
    @Schema(description = "已成交数量")
    private BigDecimal executedQty;

    /**
     * 累计成交金额
     */
    @Schema(description = "累计成交金额")
    private BigDecimal cumulativeQuoteQty;

    /**
     * 订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)
     */
    @Schema(description = "订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)")
    private String status;

    /**
     * 有效方式(GTC,IOC,FOK)
     */
    @Schema(description = "有效方式(GTC,IOC,FOK)")
    private String timeInForce;

    /**
     * 订单类型(LIMIT,MARKET,STOP_LOSS等)
     */
    @Schema(description = "订单类型(LIMIT,MARKET,STOP_LOSS等)")
    private String type;

    /**
     * 订单方向(BUY,SELL)
     */
    @Schema(description = "订单方向(BUY,SELL)")
    private String side;

    /**
     * 止损价格
     */
    @Schema(description = "止损价格")
    private BigDecimal stopPrice;

    /**
     * 冰山订单数量
     */
    @Schema(description = "冰山订单数量")
    private BigDecimal icebergQty;

    /**
     * 订单创建时间
     */
    @Schema(description = "订单创建时间")
    private LocalDateTime orderTime;

    /**
     * 订单更新时间
     */
    @Schema(description = "订单更新时间")
    private LocalDateTime updateTime;

    /**
     * 订单是否有效
     */
    @Schema(description = "订单是否有效")
    private Integer isWorking;

    /**
     * 原始下单金额(市价单)
     */
    @Schema(description = "原始下单金额(市价单)")
    private BigDecimal origQuoteOrderQty;

    /**
     * OCO订单列表ID(-1表示非OCO)
     */
    @Schema(description = "OCO订单列表ID(-1表示非OCO)")
    private Long orderListId;

}
