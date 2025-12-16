package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * BinanceKlineConfigVO Binance K线同步配置视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceKlineConfigVO Binance K线同步配置视图对象")
public record BinanceKlineConfigVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* 交易对符号,如BTCUSDT */
    @Schema(description = "交易对符号,如BTCUSDT")
    String symbol,
    /* K线周期(1m,5m,1h,1d等) */
    @Schema(description = "K线周期(1m,5m,1h,1d等)")
    String interval,
    /* 配置的同步起始时间 */
    @Schema(description = "配置的同步起始时间")
    LocalDateTime startTime,
    /* 上次完整性检查/同步完成的时间点 */
    @Schema(description = "上次完整性检查/同步完成的时间点")
    LocalDateTime lastCheckTime,
    /* 状态(1:启用, 0:暂停) */
    @Schema(description = "状态(1:启用, 0:暂停)")
    Integer status,
    /* 备注 */
    @Schema(description = "备注")
    String remark
) {
}