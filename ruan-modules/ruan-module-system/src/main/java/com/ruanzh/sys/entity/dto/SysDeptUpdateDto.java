package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.sys.entity.SysDept;

/**
 * 部门表更新DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "部门表更新DTO")
public record SysDeptUpdateDto(
    
    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    UUID id,
    
    @NotBlank(message = "部门名称不能为空")
    @Size(max = 50, message = "部门名称长度不能超过50个字符")
    @Schema(description = "部门名称")
    String deptName,
    
    @Schema(description = "上级部门")
    UUID parentId,
    
    @Size(max = 50, message = "部门编码长度不能超过50个字符")
    @Schema(description = "部门编码")
    String deptCode,
    
    @Schema(description = "部门层级")
    Integer deptLevel,
    
    @Size(max = 500, message = "部门路径长度不能超过500个字符")
    @Schema(description = "部门路径")
    String deptPath,
    
    @Schema(description = "部门主管")
    UUID leaderAccountId,
    
    @Size(max = 20, message = "联系电话长度不能超过20个字符")
    @Schema(description = "联系电话")
    String phone,
    
    @Size(max = 50, message = "邮箱长度不能超过50个字符")
    @Email(message = "邮箱格式不正确")
    @Schema(description = "邮箱")
    String email,
    
    @Schema(description = "状态")
    Integer status,
    
    @Schema(description = "显示顺序")
    Integer sortOrder
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysDept实体
     */
    public SysDept toEntity(SysDept existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setDeptName(this.deptName());
        existingEntity.setParentId(this.parentId());
        existingEntity.setDeptCode(this.deptCode());
        existingEntity.setDeptLevel(this.deptLevel());
        existingEntity.setDeptPath(this.deptPath());
        existingEntity.setLeaderAccountId(this.leaderAccountId());
        existingEntity.setPhone(this.phone());
        existingEntity.setEmail(this.email());
        existingEntity.setStatus(this.status());
        existingEntity.setSortOrder(this.sortOrder());
        return existingEntity;
    }
}
