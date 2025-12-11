package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceSpotBalance;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BinanceSpotBalanceUR 现货余额更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceSpotBalance.class, reverseConvertGenerate = false)
public record BinanceSpotBalanceUR(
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
        /* 快照时间 */
        @Schema(description = "快照时间")
        LocalDateTime snapshotTime
) {
}