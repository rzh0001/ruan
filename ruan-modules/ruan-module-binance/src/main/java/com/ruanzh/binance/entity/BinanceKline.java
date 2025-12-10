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
 * K线数据表 实体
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
@Schema(description = "K线数据表")
@Table("binance_kline")
public class BinanceKline  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * 交易对符号
     */
    @Schema(description = "交易对符号")
    private String symbol;

    /**
     * K线周期(1m,5m,15m,1h,4h,1d等)
     */
    @Schema(description = "K线周期(1m,5m,15m,1h,4h,1d等)")
    private String interval;

    /**
     * 开盘时间
     */
    @Schema(description = "开盘时间")
    private LocalDateTime openTime;

    /**
     * 开盘价
     */
    @Schema(description = "开盘价")
    private BigDecimal openPrice;

    /**
     * 最高价
     */
    @Schema(description = "最高价")
    private BigDecimal highPrice;

    /**
     * 最低价
     */
    @Schema(description = "最低价")
    private BigDecimal lowPrice;

    /**
     * 收盘价
     */
    @Schema(description = "收盘价")
    private BigDecimal closePrice;

    /**
     * 成交量(基础资产)
     */
    @Schema(description = "成交量(基础资产)")
    private BigDecimal volume;

    /**
     * 收盘时间
     */
    @Schema(description = "收盘时间")
    private LocalDateTime closeTime;

    /**
     * 成交额(计价资产)
     */
    @Schema(description = "成交额(计价资产)")
    private BigDecimal quoteVolume;

    /**
     * 成交笔数
     */
    @Schema(description = "成交笔数")
    private Integer tradeCount;

    /**
     * 主动买入成交量(基础资产)
     */
    @Schema(description = "主动买入成交量(基础资产)")
    private BigDecimal takerBuyBaseVolume;

    /**
     * 主动买入成交额(计价资产)
     */
    @Schema(description = "主动买入成交额(计价资产)")
    private BigDecimal takerBuyQuoteVolume;

}
