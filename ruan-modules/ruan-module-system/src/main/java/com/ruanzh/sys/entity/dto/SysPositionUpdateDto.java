package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysPosition;

/**
 * 职位表更新DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "职位表更新DTO")
public record SysPositionUpdateDto(
    
    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    UUID id,
    
    @NotBlank(message = "职位名称不能为空")
    @Size(max = 50, message = "职位名称长度不能超过50个字符")
    @Schema(description = "职位名称")
    String positionName,
    
    @Size(max = 50, message = "职位编码长度不能超过50个字符")
    @Schema(description = "职位编码")
    String positionCode,
    
    @Schema(description = "职位级别")
    Integer positionLevel,
    
    @Size(max = 200, message = "职位描述长度不能超过200个字符")
    @Schema(description = "职位描述")
    String description,
    
    @Schema(description = "状态")
    Integer status
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysPosition实体
     */
    public SysPosition toEntity(SysPosition existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setPositionName(this.positionName());
        existingEntity.setPositionCode(this.positionCode());
        existingEntity.setPositionLevel(this.positionLevel());
        existingEntity.setDescription(this.description());
        existingEntity.setStatus(this.status());
        return existingEntity;
    }
}
