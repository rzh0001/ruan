package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysDictData;

/**
 * 字典数据表更新DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典数据表更新DTO")
public record SysDictDataUpdateDto(
    
    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    UUID id,
    
    @NotBlank(message = "字典标识不能为空")
    @Size(max = 100, message = "字典标识长度不能超过100个字符")
    @Schema(description = "字典标识")
    String dictCode,
    
    @NotBlank(message = "数据标签不能为空")
    @Size(max = 100, message = "数据标签长度不能超过100个字符")
    @Schema(description = "数据标签")
    String dictLabel,
    
    @NotBlank(message = "数据键值不能为空")
    @Size(max = 100, message = "数据键值长度不能超过100个字符")
    @Schema(description = "数据键值")
    String dictValue,
    
    @Schema(description = "上级节点")
    UUID parentId,
    
    @NotNull(message = "显示顺序不能为空")
    @Schema(description = "显示顺序")
    Integer sortOrder,
    
    @Size(max = 100, message = "标签颜色长度不能超过100个字符")
    @Schema(description = "标签颜色")
    String tagColor,
    
    @Size(max = 500, message = "备注长度不能超过500个字符")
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
