package com.ruanzh.binance.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * BinanceAccountQueryDto Binance账户查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record BinanceAccountQueryDto(
        /* 账户名称 */
        @Size(max = 50)
        @Schema(description = "账户名称")
        String accountName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}