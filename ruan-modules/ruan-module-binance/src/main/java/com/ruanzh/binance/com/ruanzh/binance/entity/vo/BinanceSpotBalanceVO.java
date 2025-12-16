package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceSpotBalanceVO 现货余额视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceSpotBalanceVO 现货余额视图对象")
public record BinanceSpotBalanceVO(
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
    /* 快照时间 */
    @Schema(description = "快照时间")
    LocalDateTime snapshotTime
) {
}