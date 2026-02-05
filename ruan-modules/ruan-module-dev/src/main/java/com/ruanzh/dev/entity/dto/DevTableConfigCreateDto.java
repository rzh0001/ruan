package com.ruanzh.dev.entity.dto;

import com.ruanzh.dev.entity.DevTableConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 表配置创建DTO
 * 用于创建新的表配置
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigCreateDto(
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
    String childRelationField
) {
    
    /**
     * 转换为实体对象
     * 
     * @return DevTableConfig实体
     */
    public DevTableConfig toEntity() {
        DevTableConfig entity = new DevTableConfig();
        entity.setTableName(this.tableName);
        entity.setTableComment(this.tableComment);
        entity.setModuleName(this.moduleName);
        entity.setPackageName(this.packageName);
        entity.setClassName(this.className);
        entity.setFunctionName(this.functionName);
        
        // 设置生成模式
        entity.setGenerationMode(this.generationMode != null ? this.generationMode : 1);
        
        // 兼容旧的isTree字段
        if (this.isTree != null) {
            entity.setIsTree(this.isTree ? 1 : 0);
            // 如果没有设置generationMode，根据isTree推断
            if (this.generationMode == null) {
                entity.setGenerationMode(this.isTree ? 2 : 1);
            }
        } else {
            entity.setIsTree(entity.getGenerationMode() != null && entity.getGenerationMode() == 2 ? 1 : 0);
        }
        
        entity.setTreeNodeField(this.treeNodeField);
        entity.setTreeNameField(this.treeNameField);
        entity.setTreeCodeField(this.treeCodeField);
        entity.setChildTable(this.childTable);
        entity.setParentRelationField(this.parentRelationField);
        entity.setChildRelationField(this.childRelationField);
        
        return entity;
    }
}