package com.ruanzh.dev.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 开发工具字段配置表 实体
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
@Schema(description = "开发工具字段配置表")
@Table("dev_column_config")
public class DevColumnConfig extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 配置ID
     */
    @Schema(description = "配置ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID configId;

    /**
     * 数据库字段名
     */
    @Schema(description = "数据库字段名")
    private String columnName;

    /**
     * 数据库字段类型
     */
    @Schema(description = "数据库字段类型")
    private String columnType;

    /**
     * 字段长度
     */
    @Schema(description = "字段长度")
    private Integer columnLength;

    /**
     * 是否可为空：0-否 1-是
     */
    @Schema(description = "是否可为空：0-否 1-是")
    private Integer isNullable;

    /**
     * 默认值
     */
    @Schema(description = "默认值")
    private String columnDefault;

    /**
     * 字段注释
     */
    @Schema(description = "字段注释")
    private String columnComment;

    /**
     * 是否主键：0-否 1-是
     */
    @Schema(description = "是否主键：0-否 1-是")
    private Integer isPrimaryKey;

    /**
     * Java字段名
     */
    @Schema(description = "Java字段名")
    private String javaFieldName;

    /**
     * Java类型
     */
    @Schema(description = "Java类型")
    private String javaType;

    /**
     * 字段显示名称
     */
    @Schema(description = "字段显示名称")
    private String fieldLabel;

    /**
     * 字段描述
     */
    @Schema(description = "字段描述")
    private String fieldDescription;

    /**
     * 排序
     */
    @Schema(description = "排序")
    private Integer sortOrder;

    /**
     * 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image,color
     */
    @Schema(description = "表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image,color")
    private String formType;

    /**
     * 是否必填：0-否 1-是
     */
    @Schema(description = "是否必填：0-否 1-是")
    private Integer isRequired;



    /**
     * 最小长度
     */
    @Schema(description = "最小长度")
    private Integer minLength;

    /**
     * 最大长度
     */
    @Schema(description = "最大长度")
    private Integer maxLength;

    /**
     * 最小值
     */
    @Schema(description = "最小值")
    private BigDecimal minValue;

    /**
     * 最大值
     */
    @Schema(description = "最大值")
    private BigDecimal maxValue;

    /**
     * 正则表达式
     */
    @Schema(description = "正则表达式")
    private String regexPattern;

    /**
     * 验证失败消息
     */
    @Schema(description = "验证失败消息")
    private String validationMessage;

    /**
     * 是否查询字段：0-否 1-是
     */
    @Schema(description = "是否查询字段：0-否 1-是")
    private Integer isQueryField;

    /**
     * 查询类型：eq,ne,like,gt,ge,lt,le,in,between
     */
    @Schema(description = "查询类型：eq,ne,like,gt,ge,lt,le,in,between")
    private String queryType;

    /**
     * 是否在列表显示：0-否 1-是
     */
    @Schema(description = "是否在列表显示：0-否 1-是")
    private Integer isListShow;

    /**
     * 默认显示配置：0-否 1-是
     */
    @Schema(description = "默认显示配置：0-否 1-是")
    private Integer isDefaultShow;

    /**
     * 列表列宽度
     */
    @Schema(description = "列表列宽度")
    private Integer listWidth;

    /**
     * 是否可排序：0-否 1-是
     */
    @Schema(description = "是否可排序：0-否 1-是")
    private Integer isSortable;

    /**
     * 数据字典编码
     */
    @Schema(description = "数据字典编码")
    private String dictCode;

    /**
     * 自定义选项JSON
     */
    @Schema(description = "自定义选项JSON")
    private String customOptions;

    /**
     * 选项数据API地址
     */
    @Schema(description = "选项数据API地址")
    private String optionsApiUrl;

    /**
     * 选项标签字段
     */
    @Schema(description = "选项标签字段")
    private String optionLabelField;

    /**
     * 选项值字段
     */
    @Schema(description = "选项值字段")
    private String optionValueField;

    /**
     * 是否忽略：0-否 1-是（用于@JsonIgnore）
     */
    @Schema(description = "是否忽略：0-否 1-是（用于@JsonIgnore）")
    @Builder.Default
    private Integer isIgnored = 0;

    /**
     * 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑
     */
    @Schema(description = "是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑")
    @Builder.Default
    private Integer isEditable = 1;

}