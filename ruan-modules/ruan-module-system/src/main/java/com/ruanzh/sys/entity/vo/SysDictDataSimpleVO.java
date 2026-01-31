package com.ruanzh.sys.entity.vo;

import com.ruanzh.sys.entity.SysDictData;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 字典数据精简视图对象
 * 只包含前端必要的字段，减少数据传输量
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典数据精简视图对象")
public record SysDictDataSimpleVO(
    @Schema(description = "字典编码")
    String dictCode,
    
    @Schema(description = "字典标签")
    String dictLabel,
    
    @Schema(description = "字典值")
    String dictValue,
    
    @Schema(description = "排序")
    Integer sortOrder,
    
    @Schema(description = "标签颜色")
    String tagColor
) {
    
    /**
     * 从实体对象转换为精简VO
     *
     * @param entity 字典数据实体
     * @return 精简VO
     */
    public static SysDictDataSimpleVO of(SysDictData entity) {
        if (entity == null) {
            return null;
        }
        
        return new SysDictDataSimpleVO(
            entity.getDictCode(),
            entity.getDictLabel(),
            entity.getDictValue(),
            entity.getSortOrder(),
            entity.getTagColor()
        );
    }
}