package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceMarginBalanceVO 杠杆余额视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceMarginBalanceVO 杠杆余额视图对象")
public record BinanceMarginBalanceVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* Binance账户ID */
    @Schema(description = "Binance账户ID")
    Long accountId,
    /* 资产名称 */
    @Schema(description = "资产名称")
    String asset,
    /* 可用余额 */
    @Schema(description = "可用余额")
    BigDecimal free,
    /* 冻结余额 */
    @Schema(description = "冻结余额")
    BigDecimal locked,
    /* 借款金额 */
    @Schema(description = "借款金额")
    BigDecimal borrowed,
    /* 应还利息 */
    @Schema(description = "应还利息")
    BigDecimal interest,
    /* 净资产 */
    @Schema(description = "净资产")
    BigDecimal netAsset,
    /* 是否逐仓(0:全仓, 1:逐仓) */
    @Schema(description = "是否逐仓(0:全仓, 1:逐仓)")
    Integer isIsolated,
    /* 快照时间 */
    @Schema(description = "快照时间")
    LocalDateTime snapshotTime
) {
}