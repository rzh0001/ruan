package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceEarnBalanceVO 理财余额视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceEarnBalanceVO 理财余额视图对象")
public record BinanceEarnBalanceVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* Binance账户ID */
    @Schema(description = "Binance账户ID")
    Long accountId,
    /* 资产名称 */
    @Schema(description = "资产名称")
    String asset,
    /* 总持有数量 */
    @Schema(description = "总持有数量")
    BigDecimal totalAmount,
    /* 抵押数量 */
    @Schema(description = "抵押数量")
    BigDecimal collateralAmount,
    /* 锁定数量 */
    @Schema(description = "锁定数量")
    BigDecimal lockedAmount,
    /* 活期数量 */
    @Schema(description = "活期数量")
    BigDecimal flexibleAmount,
    /* 产品类型 */
    @Schema(description = "产品类型")
    String productType,
    /* 快照时间 */
    @Schema(description = "快照时间")
    LocalDateTime snapshotTime
) {
}