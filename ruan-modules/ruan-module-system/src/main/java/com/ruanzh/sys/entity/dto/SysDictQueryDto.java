package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysDictQueryDto 字典查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictQueryDto(
        /* 字典名称 */
        @Size(max = 100)
        @Schema(description = "字典名称")
        String dictName,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}