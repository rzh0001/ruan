package com.ruanzh.binance.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * BinanceSymbolQueryDto 交易对信息查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record BinanceSymbolQueryDto(
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}