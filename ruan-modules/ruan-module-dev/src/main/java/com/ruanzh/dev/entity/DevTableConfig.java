package com.ruanzh.dev.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 开发工具表配置表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "开发工具表配置表")
@Table("dev_table_config")
public class DevTableConfig extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 表名
     */
    @Schema(description = "表名")
    private String tableName;

    /**
     * 表注释
     */
    @Schema(description = "表注释")
    private String tableComment;

    /**
     * 模块名称
     */
    @Schema(description = "模块名称")
    private String moduleName;

    /**
     * 包名
     */
    @Schema(description = "包名")
    private String packageName;

    /**
     * 类名
     */
    @Schema(description = "类名")
    private String className;

    /**
     * 功能名称
     */
    @Schema(description = "功能名称")
    private String functionName;

    /**
     * 是否树形结构：0-否 1-是
     */
    @Schema(description = "是否树形结构：0-否 1-是")
    private Integer isTree;

    /**
     * 树节点字段名
     */
    @Schema(description = "树节点字段名")
    private String treeNodeField;

    /**
     * 树节点名称字段
     */
    @Schema(description = "树节点名称字段")
    private String treeNameField;

    /**
     * 树节点编码字段
     */
    @Schema(description = "树节点编码字段")
    private String treeCodeField;

}