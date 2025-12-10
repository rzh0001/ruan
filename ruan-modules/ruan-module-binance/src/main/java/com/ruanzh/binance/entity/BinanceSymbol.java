package com.ruanzh.binance.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 交易对信息表 实体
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
@Schema(description = "交易对信息表")
@Table("binance_symbol")
public class BinanceSymbol  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * 交易对符号,如BTCUSDT
     */
    @Schema(description = "交易对符号,如BTCUSDT")
    private String symbol;

    /**
     * 基础资产,如BTC
     */
    @Schema(description = "基础资产,如BTC")
    private String baseAsset;

    /**
     * 计价资产,如USDT
     */
    @Schema(description = "计价资产,如USDT")
    private String quoteAsset;

    /**
     * 交易对状态(TRADING,BREAK等)
     */
    @Schema(description = "交易对状态(TRADING,BREAK等)")
    private String status;

    /**
     * 是否启用监控
     */
    @Schema(description = "是否启用监控")
    private Integer isActive;

}
