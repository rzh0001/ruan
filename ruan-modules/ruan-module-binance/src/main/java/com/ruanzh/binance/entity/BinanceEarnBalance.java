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
 * 理财余额表 实体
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
@Schema(description = "理财余额表")
@Table("binance_earn_balance")
public class BinanceEarnBalance  extends BaseEntity {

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
     * 总持有数量
     */
    @Schema(description = "总持有数量")
    private BigDecimal totalAmount;

    /**
     * 抵押数量
     */
    @Schema(description = "抵押数量")
    private BigDecimal collateralAmount;

    /**
     * 锁定数量
     */
    @Schema(description = "锁定数量")
    private BigDecimal lockedAmount;

    /**
     * 活期数量
     */
    @Schema(description = "活期数量")
    private BigDecimal flexibleAmount;

    /**
     * 产品类型
     */
    @Schema(description = "产品类型")
    private String productType;

    /**
     * 快照时间
     */
    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

}
