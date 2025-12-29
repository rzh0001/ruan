package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.dev.entity.DevTableConfig;


/**
 * DevTableConfigCreateDto 开发工具配置创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigCreateDto(
        /* 表名 */
        @NotBlank(message = "表名不能为空")
        @Size(max = 100, message = "表名长度不能超过100个字符")
        @Schema(description = "表名")
        String tableName,
        /* 表注释 */
        @Size(max = 500)
        @Schema(description = "表注释")
        String tableComment,
        /* 模块名称 */
        @NotBlank(message = "模块名称不能为空")
        @Size(max = 50, message = "模块名称长度不能超过50个字符")
        @Schema(description = "模块名称")
        String moduleName,
        /* 包名 */
        @NotBlank(message = "包名不能为空")
        @Size(max = 200, message = "包名长度不能超过200个字符")
        @Schema(description = "包名")
        String packageName,
        /* 类名 */
        @NotBlank(message = "类名不能为空")
        @Size(max = 100, message = "类名长度不能超过100个字符")
        @Schema(description = "类名")
        String className,
        /* 功能名称 */
        @NotBlank(message = "功能名称不能为空")
        @Size(max = 100, message = "功能名称长度不能超过100个字符")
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
     * @return DevTableConfig实体
     */
    public DevTableConfig toEntity() {
        DevTableConfig entity = new DevTableConfig();
        entity.setTableName(this.tableName());
        entity.setTableComment(this.tableComment());
        entity.setModuleName(this.moduleName());
        entity.setPackageName(this.packageName());
        entity.setClassName(this.className());
        entity.setFunctionName(this.functionName());
        entity.setAuthor(this.author());
        entity.setGenEntity(this.genEntity());
        entity.setGenController(this.genController());
        entity.setGenService(this.genService());
        entity.setGenMapper(this.genMapper());
        entity.setGenDto(this.genDto());
        entity.setGenVo(this.genVo());
        entity.setGenFrontend(this.genFrontend());
        entity.setBackendPath(this.backendPath());
        entity.setFrontendPath(this.frontendPath());
        entity.setIsTreeStructure(this.isTreeStructure());
        entity.setParentIdField(this.parentIdField());
        entity.setTreeNameField(this.treeNameField());
        entity.setTreeCodeField(this.treeCodeField());
        entity.setTreeSortField(this.treeSortField());
        entity.setTreeLevelField(this.treeLevelField());
        entity.setTreePathField(this.treePathField());
        entity.setConfigStatus(this.configStatus());
        return entity;
    }
}