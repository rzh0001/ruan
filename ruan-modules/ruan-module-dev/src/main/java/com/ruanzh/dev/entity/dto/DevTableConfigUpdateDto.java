package com.ruanzh.dev.entity.dto;
import java.util.UUID;

import com.ruanzh.dev.entity.DevTableConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 表配置更新DTO
 * 用于更新表配置
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigUpdateDto(
    /** 主键ID */
    @Schema(description = "主键ID")
    @NotNull(message = "ID不能为空")
    UUID id,
    
    /** 表名 */
    @Schema(description = "表名")
    @NotBlank(message = "表名不能为空")
    String tableName,
    
    /** 表注释 */
    @Schema(description = "表注释")
    String tableComment,
    
    /** 模块名称 */
    @Schema(description = "模块名称")
    @NotBlank(message = "模块名称不能为空")
    String moduleName,
    
    /** 包名 */
    @Schema(description = "包名")
    @NotBlank(message = "包名不能为空")
    String packageName,
    
    /** 类名 */
    @Schema(description = "类名")
    @NotBlank(message = "类名不能为空")
    String className,
    
    /** 功能名称 */
    @Schema(description = "功能名称")
    @NotBlank(message = "功能名称不能为空")
    String functionName,
    
    /** 生成模式 */
    @Schema(description = "生成模式：1-普通CRUD 2-树形结构 3-母子表模式")
    Integer generationMode,
    
    /** 是否树形结构（兼容字段） */
    @Schema(description = "是否树形结构（兼容字段）")
    @Deprecated
    Boolean isTree,
    
    /** 树节点字段名 */
    @Schema(description = "树节点字段名")
    String treeNodeField,
    
    /** 树节点名称字段 */
    @Schema(description = "树节点名称字段")
    String treeNameField,
    
    /** 树节点编码字段 */
    @Schema(description = "树节点编码字段")
    String treeCodeField,
    
    /** 母子表模式-子表名称 */
    @Schema(description = "母子表模式-子表名称")
    String childTable,
    
    /** 母子表模式-母表关联字段名 */
    @Schema(description = "母子表模式-母表关联字段名")
    String parentRelationField,
    
    /** 母子表模式-子表关联字段名 */
    @Schema(description = "母子表模式-子表关联字段名")
    String childRelationField,
    
    /** 字段配置列表 */
    @Schema(description = "字段配置列表")
    @Valid
    List<DevColumnConfigCreateDto> columnConfigs
) {
    
    /**
     * 转换为实体对象（用于更新现有实体）
     * 
     * @param existingEntity 现有实体
     * @return 更新后的实体
     */
    public DevTableConfig toEntity(DevTableConfig existingEntity) {
        existingEntity.setId(this.id);
        existingEntity.setTableName(this.tableName);
        existingEntity.setTableComment(this.tableComment);
        existingEntity.setModuleName(this.moduleName);
        existingEntity.setPackageName(this.packageName);
        existingEntity.setClassName(this.className);
        existingEntity.setFunctionName(this.functionName);
        
        // 设置生成模式
        existingEntity.setGenerationMode(this.generationMode != null ? this.generationMode : 1);
        
        // 兼容旧的isTree字段
        if (this.isTree != null) {
            existingEntity.setIsTree(this.isTree ? 1 : 0);
            // 如果没有设置generationMode，根据isTree推断
            if (this.generationMode == null) {
                existingEntity.setGenerationMode(this.isTree ? 2 : 1);
            }
        } else {
            existingEntity.setIsTree(existingEntity.getGenerationMode() != null && existingEntity.getGenerationMode() == 2 ? 1 : 0);
        }
        
        existingEntity.setTreeNodeField(this.treeNodeField);
        existingEntity.setTreeNameField(this.treeNameField);
        existingEntity.setTreeCodeField(this.treeCodeField);
        existingEntity.setChildTable(this.childTable);
        existingEntity.setParentRelationField(this.parentRelationField);
        existingEntity.setChildRelationField(this.childRelationField);
        
        return existingEntity;
    }
}