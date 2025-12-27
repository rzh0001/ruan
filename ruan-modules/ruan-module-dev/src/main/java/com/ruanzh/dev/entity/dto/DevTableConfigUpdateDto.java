package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.dev.entity.DevTableConfig;


/**
 * DevTableConfigUpdateDto 开发工具配置更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigUpdateDto(
        /* 主键ID */
        @NotNull
        @Schema(description = "主键ID")
        Long id,
        /* 表名 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "表名")
        String tableName,
        /* 表注释 */
        @Size(max = 500)
        @Schema(description = "表注释")
        String tableComment,
        /* 模块名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "模块名称")
        String moduleName,
        /* 包名 */
        @NotBlank
        @Size(max = 200)
        @Schema(description = "包名")
        String packageName,
        /* 类名 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "类名")
        String className,
        /* 功能名称 */
        @NotBlank
        @Size(max = 100)
        @Schema(description = "功能名称")
        String functionName,
        /* 作者 */
        @Size(max = 50)
        @Schema(description = "作者")
        String author,
        /* 是否生成实体类：0-否 1-是 */
        @Schema(description = "是否生成实体类：0-否 1-是")
        Integer genEntity,
        /* 是否生成控制器：0-否 1-是 */
        @Schema(description = "是否生成控制器：0-否 1-是")
        Integer genController,
        /* 是否生成服务层：0-否 1-是 */
        @Schema(description = "是否生成服务层：0-否 1-是")
        Integer genService,
        /* 是否生成Mapper：0-否 1-是 */
        @Schema(description = "是否生成Mapper：0-否 1-是")
        Integer genMapper,
        /* 是否生成DTO：0-否 1-是 */
        @Schema(description = "是否生成DTO：0-否 1-是")
        Integer genDto,
        /* 是否生成VO：0-否 1-是 */
        @Schema(description = "是否生成VO：0-否 1-是")
        Integer genVo,
        /* 是否生成前端代码：0-否 1-是 */
        @Schema(description = "是否生成前端代码：0-否 1-是")
        Integer genFrontend,
        /* 后端代码路径 */
        @Size(max = 500)
        @Schema(description = "后端代码路径")
        String backendPath,
        /* 前端代码路径 */
        @Size(max = 500)
        @Schema(description = "前端代码路径")
        String frontendPath,
        /* 是否树形结构：0-否 1-是 */
        @Schema(description = "是否树形结构：0-否 1-是")
        Integer isTreeStructure,
        /* 父ID字段名 */
        @Size(max = 100)
        @Schema(description = "父ID字段名")
        String parentIdField,
        /* 树节点名称字段 */
        @Size(max = 100)
        @Schema(description = "树节点名称字段")
        String treeNameField,
        /* 树节点编码字段 */
        @Size(max = 100)
        @Schema(description = "树节点编码字段")
        String treeCodeField,
        /* 树节点排序字段 */
        @Size(max = 100)
        @Schema(description = "树节点排序字段")
        String treeSortField,
        /* 树层级字段 */
        @Size(max = 100)
        @Schema(description = "树层级字段")
        String treeLevelField,
        /* 树路径字段 */
        @Size(max = 100)
        @Schema(description = "树路径字段")
        String treePathField,
        /* 配置状态：0-草稿 1-已完成 */
        @Schema(description = "配置状态：0-草稿 1-已完成")
        Integer configStatus
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return DevTableConfig实体
     */
    public DevTableConfig toEntity(DevTableConfig existingEntity) {
        existingEntity.setId(this.id());
        existingEntity.setTableName(this.tableName());
        existingEntity.setTableComment(this.tableComment());
        existingEntity.setModuleName(this.moduleName());
        existingEntity.setPackageName(this.packageName());
        existingEntity.setClassName(this.className());
        existingEntity.setFunctionName(this.functionName());
        existingEntity.setAuthor(this.author());
        existingEntity.setGenEntity(this.genEntity());
        existingEntity.setGenController(this.genController());
        existingEntity.setGenService(this.genService());
        existingEntity.setGenMapper(this.genMapper());
        existingEntity.setGenDto(this.genDto());
        existingEntity.setGenVo(this.genVo());
        existingEntity.setGenFrontend(this.genFrontend());
        existingEntity.setBackendPath(this.backendPath());
        existingEntity.setFrontendPath(this.frontendPath());
        existingEntity.setIsTreeStructure(this.isTreeStructure());
        existingEntity.setParentIdField(this.parentIdField());
        existingEntity.setTreeNameField(this.treeNameField());
        existingEntity.setTreeCodeField(this.treeCodeField());
        existingEntity.setTreeSortField(this.treeSortField());
        existingEntity.setTreeLevelField(this.treeLevelField());
        existingEntity.setTreePathField(this.treePathField());
        existingEntity.setConfigStatus(this.configStatus());
        return existingEntity;
    }
}