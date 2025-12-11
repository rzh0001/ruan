package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceEarnBalance;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceEarnBalanceUR 理财余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceEarnBalance.class, reverseConvertGenerate = false)
public record BinanceEarnBalanceUR(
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
        @Size(max = 20)
        @Schema(description = "产品类型")
        String productType,
        /* 快照时间 */
        @Schema(description = "快照时间")
        LocalDateTime snapshotTime
) {
}