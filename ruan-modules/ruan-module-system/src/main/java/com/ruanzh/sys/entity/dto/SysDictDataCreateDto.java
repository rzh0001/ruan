package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysDictData;


/**
 * SysDictDataCreateDto 字典数据创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictDataCreateDto(
        /* 字典标识 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典标识")
        String dictCode,
        /* 字典标签 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典标签")
        String dictLabel,
        /* 字典键值 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典键值")
        String dictValue,
        /* 父级字典ID：0表示顶级 */
        @Schema(description = "父级字典ID：0表示顶级")
        Long parentId,
        /* 显示顺序 */
        @NotNull
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 标签颜色 */
        @Size(max = 100)
        @Schema(description = "标签颜色")
        String tagColor,
        /* 备注 */
        @Size(max = 500)
        @Schema(description = "备注")
        String remark
) {
    
    /**
     * 转换为实体对象
     * 
     * @return SysDictData实体
     */
    public SysDictData toEntity() {
        SysDictData entity = new SysDictData();
        entity.setDictCode(this.dictCode());
        entity.setDictLabel(this.dictLabel());
        entity.setDictValue(this.dictValue());
        entity.setParentId(this.parentId());
        entity.setSortOrder(this.sortOrder());
        entity.setTagColor(this.tagColor());
        entity.setRemark(this.remark());
        return entity;
    }
}