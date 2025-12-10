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
 * 成交记录表 实体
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
@Schema(description = "成交记录表")
@Table("binance_trade")
public class BinanceTrade  extends BaseEntity {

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
     * Binance成交ID
     */
    @Schema(description = "Binance成交ID")
    private Long tradeId;

    /**
     * 订单ID
     */
    @Schema(description = "订单ID")
    private Long orderId;

    /**
     * 成交价格
     */
    @Schema(description = "成交价格")
    private BigDecimal price;

    /**
     * 成交数量
     */
    @Schema(description = "成交数量")
    private BigDecimal qty;

    /**
     * 成交金额
     */
    @Schema(description = "成交金额")
    private BigDecimal quoteQty;

    /**
     * 手续费
     */
    @Schema(description = "手续费")
    private BigDecimal commission;

    /**
     * 手续费资产
     */
    @Schema(description = "手续费资产")
    private String commissionAsset;

    /**
     * 成交时间
     */
    @Schema(description = "成交时间")
    private LocalDateTime tradeTime;

    /**
     * 是否为买方
     */
    @Schema(description = "是否为买方")
    private Integer isBuyer;

    /**
     * 是否为挂单方
     */
    @Schema(description = "是否为挂单方")
    private Integer isMaker;

    /**
     * 是否为最优匹配
     */
    @Schema(description = "是否为最优匹配")
    private Integer isBestMatch;

}
