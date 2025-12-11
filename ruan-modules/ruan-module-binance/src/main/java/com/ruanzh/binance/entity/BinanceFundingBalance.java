package com.ruanzh.binance.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * Binance资金账户余额表 实体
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
@Schema(description = "Binance资金账户余额表")
@Table("binance_funding_balance")
public class BinanceFundingBalance  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * Binance账户ID
     */
    @Schema(description = "Binance账户ID")
    private Long accountId;

    /**
     * 资产名称
     */
    @Schema(description = "资产名称")
    private String asset;

    /**
     * 可用余额
     */
    @Schema(description = "可用余额")
    private BigDecimal free;

    /**
     * 冻结余额 (资金账户锁定)
     */
    @Schema(description = "冻结余额 (资金账户锁定)")
    private BigDecimal locked;

    /**
     * 冻结余额 (交易锁定)
     */
    @Schema(description = "冻结余额 (交易锁定)")
    private BigDecimal freeze;

    /**
     * 提现中
     */
    @Schema(description = "提现中")
    private BigDecimal withdrawing;

    /**
     * BTC估值
     */
    @Schema(description = "BTC估值")
    private BigDecimal btcValuation;

    /**
     * 快照时间
     */
    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

}
