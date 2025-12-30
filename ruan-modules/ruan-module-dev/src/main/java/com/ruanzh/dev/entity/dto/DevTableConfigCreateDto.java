package com.ruanzh.dev.entity.dto;

import com.ruanzh.dev.entity.DevTableConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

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
    
    /** 是否树形结构 */
    @Schema(description = "是否树形结构")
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
    
    /** 字段配置列表 */
    @Schema(description = "字段配置列表")
    @Valid
    List<DevColumnConfigCreateDto> columnConfigs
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
        entity.setIsTreeStructure(this.isTree != null ? (this.isTree ? 1 : 0) : 0);
        entity.setParentIdField(this.treeNodeField);
        entity.setTreeNameField(this.treeNameField);
        entity.setTreeCodeField(this.treeCodeField);
        return entity;
    }
}