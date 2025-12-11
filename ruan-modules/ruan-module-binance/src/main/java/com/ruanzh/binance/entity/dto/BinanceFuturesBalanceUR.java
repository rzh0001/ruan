package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceFuturesBalance;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceFuturesBalanceUR 合约余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceFuturesBalance.class, reverseConvertGenerate = false)
public record BinanceFuturesBalanceUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* Binance账户ID */
        @NotNull
        @Schema(description = "Binance账户ID")
        Long accountId,
        /* 资产名称 */
        @NotBlank
        @Size(max = 20)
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
        @NotBlank
        @Size(max = 10)
        @Schema(description = "合约类型(USDM/COINM)")
        String futuresType,
        /* 快照时间 */
        @Schema(description = "快照时间")
        LocalDateTime snapshotTime
) {
}