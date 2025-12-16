package com.ruanzh.binance.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceFundingBalanceUpdateDto Binance资金账户余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record BinanceFundingBalanceUpdateDto(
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
        @Size(max = 32)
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