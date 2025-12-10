package com.ruanzh.binance.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * Binance K线同步配置表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Binance K线同步配置表")
@Table("binance_kline_config")
public class BinanceKlineConfig  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * 交易对符号,如BTCUSDT
     */
    @Schema(description = "交易对符号,如BTCUSDT")
    private String symbol;

    /**
     * K线周期(1m,5m,1h,1d等)
     */
    @Schema(description = "K线周期(1m,5m,1h,1d等)")
    private String interval;

    /**
     * 配置的同步起始时间
     */
    @Schema(description = "配置的同步起始时间")
    private LocalDateTime startTime;

    /**
     * 上次完整性检查/同步完成的时间点
     */
    @Schema(description = "上次完整性检查/同步完成的时间点")
    private LocalDateTime lastCheckTime;

    /**
     * 状态(1:启用, 0:暂停)
     */
    @Schema(description = "状态(1:启用, 0:暂停)")
    private Integer status;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

}
