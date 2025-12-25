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
        /* 字典类型标识 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典类型标识")
        String dictType,
        /* 字典标签（显示值） */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "字典标签（显示值）")
        String dictLabel,
        /* 字典键值（实际值） */
        @NotBlank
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
        @NotNull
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
        @NotNull
        @Schema(description = "是否默认：0-否 1-是")
        Integer isDefault,
        /* 状态：0-禁用 1-启用 */
        @NotNull
        @Schema(description = "状态：0-禁用 1-启用")
        Integer status,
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
        existingEntity.setDictType(this.dictType());
        existingEntity.setDictLabel(this.dictLabel());
        existingEntity.setDictValue(this.dictValue());
        existingEntity.setParentId(this.parentId());
        existingEntity.setLevelPath(this.levelPath());
        existingEntity.setSortOrder(this.sortOrder());
        existingEntity.setCssClass(this.cssClass());
        existingEntity.setListClass(this.listClass());
        existingEntity.setIsDefault(this.isDefault());
        existingEntity.setStatus(this.status());
        existingEntity.setRemark(this.remark());
        return existingEntity;
    }
}