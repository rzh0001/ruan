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
 * 杠杆余额表 实体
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
@Schema(description = "杠杆余额表")
@Table("binance_margin_balance")
public class BinanceMarginBalance  extends BaseEntity {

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
     * 冻结余额
     */
    @Schema(description = "冻结余额")
    private BigDecimal locked;

    /**
     * 借款金额
     */
    @Schema(description = "借款金额")
    private BigDecimal borrowed;

    /**
     * 应还利息
     */
    @Schema(description = "应还利息")
    private BigDecimal interest;

    /**
     * 净资产
     */
    @Schema(description = "净资产")
    private BigDecimal netAsset;

    /**
     * 是否逐仓(0:全仓, 1:逐仓)
     */
    @Schema(description = "是否逐仓(0:全仓, 1:逐仓)")
    private Integer isIsolated;

    /**
     * 快照时间
     */
    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

}
