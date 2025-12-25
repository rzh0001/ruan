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
     * @return SysDictData实体
     */
    public SysDictData toEntity() {
        SysDictData entity = new SysDictData();
        entity.setDictType(this.dictType());
        entity.setDictLabel(this.dictLabel());
        entity.setDictValue(this.dictValue());
        entity.setParentId(this.parentId());
        entity.setLevelPath(this.levelPath());
        entity.setSortOrder(this.sortOrder());
        entity.setCssClass(this.cssClass());
        entity.setListClass(this.listClass());
        entity.setIsDefault(this.isDefault());
        entity.setStatus(this.status());
        entity.setRemark(this.remark());
        return entity;
    }
}