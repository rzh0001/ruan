package com.ruanzh.binance.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceAccountBalanceUpdateDto 账户余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record BinanceAccountBalanceUpdateDto(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* Binance账户ID */
        @NotNull
        @Schema(description = "Binance账户ID")
        Long accountId,
        /* 账户类型(SPOT/MARGIN/FUTURES/EARN) */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "账户类型(SPOT/MARGIN/FUTURES/EARN)")
        String accountType,
        /* 资产名称 */
        @NotBlank
        @Size(max = 10)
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
        LocalDateTime snapshotTime,
        /* 借款金额(仅MARGIN账户) */
        @Schema(description = "借款金额(仅MARGIN账户)")
        BigDecimal borrowed,
        /* 利息(仅MARGIN账户) */
        @Schema(description = "利息(仅MARGIN账户)")
        BigDecimal interest,
        /* 净资产(仅MARGIN账户) */
        @Schema(description = "净资产(仅MARGIN账户)")
        BigDecimal netAsset
) {
}