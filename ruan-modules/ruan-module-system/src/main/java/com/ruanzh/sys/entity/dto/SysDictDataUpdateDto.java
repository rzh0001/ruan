package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.sys.entity.SysDictData;


/**
 * SysDictDataUpdateDto 字典数据更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictDataUpdateDto(
        /* 字典数据ID */
        @NotNull
        @Schema(description = "字典数据ID")
        Long id,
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
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysDictData实体
     */
    public SysDictData toEntity(SysDictData existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setDictCode(this.dictCode());
        existingEntity.setDictLabel(this.dictLabel());
        existingEntity.setDictValue(this.dictValue());
        existingEntity.setParentId(this.parentId());
        existingEntity.setSortOrder(this.sortOrder());
        existingEntity.setTagColor(this.tagColor());
        existingEntity.setRemark(this.remark());
        return existingEntity;
    }
}