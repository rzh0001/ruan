package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceFuturesBalanceVO 合约余额视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceFuturesBalanceVO 合约余额视图对象")
public record BinanceFuturesBalanceVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* Binance账户ID */
    @Schema(description = "Binance账户ID")
    Long accountId,
    /* 资产名称 */
    @Schema(description = "资产名称")
    String asset,
    /* 账户余额 */
    @Schema(description = "账户余额")
    BigDecimal balance,
    /* 全仓钱包余额 */
    @Schema(description = "全仓钱包余额")
    BigDecimal crossWalletBalance,
    /* 全仓未实现盈亏 */
    @Schema(description = "全仓未实现盈亏")
    BigDecimal crossUnPnl,
    /* 下单可用余额 */
    @Schema(description = "下单可用余额")
    BigDecimal availableBalance,
    /* 最大可转出余额 */
    @Schema(description = "最大可转出余额")
    BigDecimal maxWithdrawAmount,
    /* 合约类型(USDM/COINM) */
    @Schema(description = "合约类型(USDM/COINM)")
    String futuresType,
    /* 快照时间 */
    @Schema(description = "快照时间")
    LocalDateTime snapshotTime
) {
}