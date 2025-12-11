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
 * 合约余额表 实体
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
@Schema(description = "合约余额表")
@Table("binance_futures_balance")
public class BinanceFuturesBalance  extends BaseEntity {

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
     * 账户余额
     */
    @Schema(description = "账户余额")
    private BigDecimal balance;

    /**
     * 全仓钱包余额
     */
    @Schema(description = "全仓钱包余额")
    private BigDecimal crossWalletBalance;

    /**
     * 全仓未实现盈亏
     */
    @Schema(description = "全仓未实现盈亏")
    private BigDecimal crossUnPnl;

    /**
     * 下单可用余额
     */
    @Schema(description = "下单可用余额")
    private BigDecimal availableBalance;

    /**
     * 最大可转出余额
     */
    @Schema(description = "最大可转出余额")
    private BigDecimal maxWithdrawAmount;

    /**
     * 合约类型(USDM/COINM)
     */
    @Schema(description = "合约类型(USDM/COINM)")
    private String futuresType;

    /**
     * 快照时间
     */
    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

}
