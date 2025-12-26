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
        /* 字典标识 */
        @Size(max = 100)
        @Schema(description = "字典标识")
        String dictCode,
        /* 字典标签 */
        @Size(max = 100)
        @Schema(description = "字典标签")
        String dictLabel,
        /* 字典键值 */
        @Size(max = 100)
        @Schema(description = "字典键值")
        String dictValue,
        /* 父级字典ID：0表示顶级 */
        @Schema(description = "父级字典ID：0表示顶级")
        Long parentId,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 标签颜色 */
        @Size(max = 100)
        @Schema(description = "标签颜色")
        String tagColor,
        /* 备注 */
        @Size(max = 500)
        @Schema(description = "备注")
        String remark,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}