package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * 开发工具表配置表视图对象
 * 用于返回表配置信息给前端
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevTableConfigVO(
    /** 主键ID */
    @Schema(description = "主键ID")
    Long id,
    
    /** 表名 */
    @Schema(description = "表名")
    String tableName,
    
    /** 表注释 */
    @Schema(description = "表注释")
    String tableComment,
    
    /** 模块名称 */
    @Schema(description = "模块名称")
    String moduleName,
    
    /** 包名 */
    @Schema(description = "包名")
    String packageName,
    
    /** 类名 */
    @Schema(description = "类名")
    String className,
    
    /** 功能名称 */
    @Schema(description = "功能名称")
    String functionName,
    
    /** 作者 */
    @Schema(description = "作者")
    String author,
    
    /** 是否生成实体类：0-否 1-是 */
    @Schema(description = "是否生成实体类：0-否 1-是")
    Integer genEntity,
    
    /** 是否生成控制器：0-否 1-是 */
    @Schema(description = "是否生成控制器：0-否 1-是")
    Integer genController,
    
    /** 是否生成服务层：0-否 1-是 */
    @Schema(description = "是否生成服务层：0-否 1-是")
    Integer genService,
    
    /** 是否生成Mapper：0-否 1-是 */
    @Schema(description = "是否生成Mapper：0-否 1-是")
    Integer genMapper,
    
    /** 是否生成DTO：0-否 1-是 */
    @Schema(description = "是否生成DTO：0-否 1-是")
    Integer genDto,
    
    /** 是否生成VO：0-否 1-是 */
    @Schema(description = "是否生成VO：0-否 1-是")
    Integer genVo,
    
    /** 是否生成前端代码：0-否 1-是 */
    @Schema(description = "是否生成前端代码：0-否 1-是")
    Integer genFrontend,
    
    /** 后端代码路径 */
    @Schema(description = "后端代码路径")
    String backendPath,
    
    /** 前端代码路径 */
    @Schema(description = "前端代码路径")
    String frontendPath,
    
    /** 是否树形结构：0-否 1-是 */
    @Schema(description = "是否树形结构：0-否 1-是")
    Integer isTreeStructure,
    
    /** 父ID字段名 */
    @Schema(description = "父ID字段名")
    String parentIdField,
    
    /** 树节点名称字段 */
    @Schema(description = "树节点名称字段")
    String treeNameField,
    
    /** 树节点编码字段 */
    @Schema(description = "树节点编码字段")
    String treeCodeField,
    
    /** 树节点排序字段 */
    @Schema(description = "树节点排序字段")
    String treeSortField,
    
    /** 树层级字段 */
    @Schema(description = "树层级字段")
    String treeLevelField,
    
    /** 树路径字段 */
    @Schema(description = "树路径字段")
    String treePathField,
    
    /** 配置状态：0-草稿 1-已完成 */
    @Schema(description = "配置状态：0-草稿 1-已完成")
    Integer configStatus,
    
    /** 创建时间 */
    @Schema(description = "创建时间")
    LocalDateTime created,
    
    /** 创建人ID */
    @Schema(description = "创建人ID")
    Long createdBy,
    
    /** 更新时间 */
    @Schema(description = "更新时间")
    LocalDateTime updated,
    
    /** 更新人ID */
    @Schema(description = "更新人ID")
    Long updatedBy,
    
    /** 乐观锁版本号 */
    @Schema(description = "乐观锁版本号")
    Long version
) {
    
    /**
     * 获取配置状态描述
     */
    public String getConfigStatusDesc() {
        return configStatus == 1 ? "已完成" : "草稿";
    }
    
    /**
     * 检查是否为树形结构
     */
    public boolean isTreeStructureEnabled() {
        return isTreeStructure != null && isTreeStructure == 1;
    }
}