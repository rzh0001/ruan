package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceKlineConfig;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * BinanceKlineConfigUR Binance K线同步配置更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = BinanceKlineConfig.class, reverseConvertGenerate = false)
public record BinanceKlineConfigUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 交易对符号,如BTCUSDT */
        @NotBlank
        @Size(max = 20)
        @Schema(description = "交易对符号,如BTCUSDT")
        String symbol,
        /* K线周期(1m,5m,1h,1d等) */
        @NotBlank
        @Size(max = 10)
        @Schema(description = "K线周期(1m,5m,1h,1d等)")
        String interval,
        /* 配置的同步起始时间 */
        @Schema(description = "配置的同步起始时间")
        LocalDateTime startTime,
        /* 上次完整性检查/同步完成的时间点 */
        @Schema(description = "上次完整性检查/同步完成的时间点")
        LocalDateTime lastCheckTime,
        /* 状态(1:启用, 0:暂停) */
        @NotNull
        @Schema(description = "状态(1:启用, 0:暂停)")
        Integer status,
        /* 备注 */
        @Size(max = 256)
        @Schema(description = "备注")
        String remark
) {
}