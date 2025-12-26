package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * SysDictDataQueryDto 字典数据查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictDataQueryDto(
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize,
    
    /* 查询条件 */
    @Schema(description = "字典类型标识")
    String dictType,
    
    @Schema(description = "字典标签")
    String dictLabel,
    
    @Schema(description = "字典键值")
    String dictValue,
    
    @Schema(description = "父级字典ID")
    Long parentId,
    
    @Schema(description = "状态")
    Integer status
) {
}