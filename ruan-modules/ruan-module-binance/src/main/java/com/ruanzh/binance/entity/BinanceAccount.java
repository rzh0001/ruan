package com.ruanzh.binance.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * Binance账户表 实体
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
@Schema(description = "Binance账户表")
@Table("binance_account")
public class BinanceAccount  extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * 账户名称
     */
    @Schema(description = "账户名称")
    private String accountName;

    /**
     * 绑定手机号
     */
    @Schema(description = "绑定手机号")
    private String mobile;

    /**
     * 绑定邮箱
     */
    @Schema(description = "绑定邮箱")
    private String email;

    /**
     * Binance API Key
     */
    @Schema(description = "Binance API Key")
    private String apiKey;

    /**
     * Binance Secret Key(加密存储)
     */
    @Schema(description = "Binance Secret Key(加密存储)")
    private String secretKey;

    /**
     * 是否启用
     */
    @Schema(description = "是否启用")
    private Integer isActive;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

}
