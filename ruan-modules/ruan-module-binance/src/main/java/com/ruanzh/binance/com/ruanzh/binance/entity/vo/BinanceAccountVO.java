package com.ruanzh.binance.com.ruanzh.binance.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * BinanceAccountVO Binance账户视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "BinanceAccountVO Binance账户视图对象")
public record BinanceAccountVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* 账户名称 */
    @Schema(description = "账户名称")
    String accountName,
    /* 绑定手机号 */
    @Schema(description = "绑定手机号")
    String mobile,
    /* 绑定邮箱 */
    @Schema(description = "绑定邮箱")
    String email,
    /* Binance API Key */
    @Schema(description = "Binance API Key")
    String apiKey,
    /* Binance Secret Key(加密存储) */
    @Schema(description = "Binance Secret Key(加密存储)")
    String secretKey,
    /* 是否启用 */
    @Schema(description = "是否启用")
    Integer isActive,
    /* 备注 */
    @Schema(description = "备注")
    String remark
) {
}