package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;


/**
 * DevTableConfigQueryDto 开发工具配置查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigQueryDto(
        /* 表名 */
        @Size(max = 100)
        @Schema(description = "表名")
        String tableName,
        /* 表注释 */
        @Size(max = 500)
        @Schema(description = "表注释")
        String tableComment,
        /* 模块名称 */
        @Size(max = 50)
        @Schema(description = "模块名称")
        String moduleName,
        /* 包名 */
        @Size(max = 200)
        @Schema(description = "包名")
        String packageName,
        /* 类名 */
        @Size(max = 100)
        @Schema(description = "类名")
        String className,
        /* 功能名称 */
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
        Integer configStatus,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}