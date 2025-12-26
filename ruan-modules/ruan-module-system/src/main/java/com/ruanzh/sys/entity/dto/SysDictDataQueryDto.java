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
    
    /* 字典标签（显示值） */
    @Size(max = 100)
    @Schema(description = "字典标签（显示值）")
    String dictLabel,
    
    /* 字典键值（实际值） */
    @Size(max = 100)
    @Schema(description = "字典键值（实际值）")
    String dictValue,
    
    /* 父级字典ID：0表示顶级 */
    @Schema(description = "父级字典ID：0表示顶级")
    Long parentId,
    
    /* 层级路径：如1/2/3 */
    @Size(max = 500)
    @Schema(description = "层级路径：如1/2/3")
    String levelPath,
    
    /* 显示顺序 */
    @Schema(description = "显示顺序")
    Integer sortOrder,
    
    /* CSS类名 */
    @Size(max = 100)
    @Schema(description = "CSS类名")
    String cssClass,
    
    /* 列表样式类名 */
    @Size(max = 100)
    @Schema(description = "列表样式类名")
    String listClass,
    
    /* 是否默认：0-否 1-是 */
    @Schema(description = "是否默认：0-否 1-是")
    Integer isDefault,
    
    /* 状态：0-禁用 1-启用 */
    @Schema(description = "状态：0-禁用 1-启用")
    Integer status,
    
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