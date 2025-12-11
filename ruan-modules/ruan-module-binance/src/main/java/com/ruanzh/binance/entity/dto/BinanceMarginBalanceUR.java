package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceMarginBalance;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceMarginBalanceUR 杠杆余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceMarginBalance.class, reverseConvertGenerate = false)
public record BinanceMarginBalanceUR(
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
        @NotNull
        @Schema(description = "是否逐仓(0:全仓, 1:逐仓)")
        Integer isIsolated,
        /* 快照时间 */
        @Schema(description = "快照时间")
        LocalDateTime snapshotTime
) {
}