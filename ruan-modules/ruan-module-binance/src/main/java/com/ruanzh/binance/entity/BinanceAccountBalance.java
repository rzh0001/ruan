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
 * 账户余额表 实体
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
@Schema(description = "账户余额表")
@Table("binance_account_balance")
public class BinanceAccountBalance  extends BaseEntity {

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
     * 账户类型(SPOT/MARGIN/FUTURES/EARN)
     */
    @Schema(description = "账户类型(SPOT/MARGIN/FUTURES/EARN)")
    private String accountType;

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
     * 快照时间
     */
    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

    /**
     * 借款金额(仅MARGIN账户)
     */
    @Schema(description = "借款金额(仅MARGIN账户)")
    private BigDecimal borrowed;

    /**
     * 利息(仅MARGIN账户)
     */
    @Schema(description = "利息(仅MARGIN账户)")
    private BigDecimal interest;

    /**
     * 净资产(仅MARGIN账户)
     */
    @Schema(description = "净资产(仅MARGIN账户)")
    private BigDecimal netAsset;

}
