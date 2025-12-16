package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceFundingBalanceVO Binance资金账户余额视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceFundingBalanceVO Binance资金账户余额视图对象")
public record BinanceFundingBalanceVO(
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
    /* 冻结余额 (资金账户锁定) */
    @Schema(description = "冻结余额 (资金账户锁定)")
    BigDecimal locked,
    /* 冻结余额 (交易锁定) */
    @Schema(description = "冻结余额 (交易锁定)")
    BigDecimal freeze,
    /* 提现中 */
    @Schema(description = "提现中")
    BigDecimal withdrawing,
    /* BTC估值 */
    @Schema(description = "BTC估值")
    BigDecimal btcValuation,
    /* 快照时间 */
    @Schema(description = "快照时间")
    LocalDateTime snapshotTime
) {
}