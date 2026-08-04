package com.ruanzh.dev.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DevColumnConfigQueryDto 开发工具字段配置查询参数
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevColumnConfigQueryDto(
        /* 配置ID */
        @Schema(description = "配置ID")
        UUID configId,
        /* 数据库字段名 */
        @Size(max = 100)
        @Schema(description = "数据库字段名")
        String columnName,
        /* 数据库字段类型 */
        @Size(max = 100)
        @Schema(description = "数据库字段类型")
        String columnType,
        /* 字段长度 */
        @Schema(description = "字段长度")
        Integer columnLength,
        /* 是否可为空：0-否 1-是 */
        @Schema(description = "是否可为空：0-否 1-是")
        Integer isNullable,
        /* 默认值 */
        @Size(max = 500)
        @Schema(description = "默认值")
        String columnDefault,
        /* 字段注释 */
        @Size(max = 500)
        @Schema(description = "字段注释")
        String columnComment,
        /* 是否主键：0-否 1-是 */
        @Schema(description = "是否主键：0-否 1-是")
        Integer isPrimaryKey,
        /* Java字段名 */
        @Size(max = 100)
        @Schema(description = "Java字段名")
        String javaFieldName,
        /* Java类型 */
        @Size(max = 100)
        @Schema(description = "Java类型")
        String javaType,
        /* 字段显示名称 */
        @Size(max = 100)
        @Schema(description = "字段显示名称")
        String fieldLabel,
        /* 字段描述 */
        @Size(max = 500)
        @Schema(description = "字段描述")
        String fieldDescription,
        /* 排序 */
        @Schema(description = "排序")
        Integer sortOrder,
        /* 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox */
        @Size(max = 50)
        @Schema(description = "表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox")
        String formType,
        /* 是否必填：0-否 1-是 */
        @Schema(description = "是否必填：0-否 1-是")
        Integer isRequired,
        /* 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑 */
        @Schema(description = "是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑")
        Integer isEditable,
        /* 最小长度 */
        @Schema(description = "最小长度")
        Integer minLength,
        /* 最大长度 */
        @Schema(description = "最大长度")
        Integer maxLength,
        /* 最小值 */
        @Schema(description = "最小值")
        BigDecimal minValue,
        /* 最大值 */
        @Schema(description = "最大值")
        BigDecimal maxValue,
        /* 正则表达式 */
        @Size(max = 500)
        @Schema(description = "正则表达式")
        String regexPattern,
        /* 验证失败消息 */
        @Size(max = 200)
        @Schema(description = "验证失败消息")
        String validationMessage,
        /* 是否查询字段：0-否 1-是 */
        @Schema(description = "是否查询字段：0-否 1-是")
        Integer isQueryField,
        /* 查询类型：eq,ne,like,gt,ge,lt,le,in,between */
        @Size(max = 50)
        @Schema(description = "查询类型：eq,ne,like,gt,ge,lt,le,in,between")
        String queryType,
        /* 是否在列表显示：0-否 1-是 */
        @Schema(description = "是否在列表显示：0-否 1-是")
        Integer isListShow,
        /* 默认显示配置：0-否 1-是 */
        @Schema(description = "默认显示配置：0-否 1-是")
        Integer isDefaultShow,
        /* 列表列宽度 */
        @Schema(description = "列表列宽度")
        Integer listWidth,
        /* 是否可排序：0-否 1-是 */
        @Schema(description = "是否可排序：0-否 1-是")
        Integer isSortable,
        /* 数据字典编码 */
        @Size(max = 100)
        @Schema(description = "数据字典编码")
        String dictCode,
        /* 自定义选项JSON */
        @Size(max = 16383)
        @Schema(description = "自定义选项JSON")
        String customOptions,
        /* 选项数据API地址 */
        @Size(max = 500)
        @Schema(description = "选项数据API地址")
        String optionsApiUrl,
        /* 选项标签字段 */
        @Size(max = 100)
        @Schema(description = "选项标签字段")
        String optionLabelField,
        /* 选项值字段 */
        @Size(max = 100)
        @Schema(description = "选项值字段")
        String optionValueField,
        /* 是否忽略：0-否 1-是（用于@JsonIgnore） */
        @Schema(description = "是否忽略：0-否 1-是（用于@JsonIgnore）")
        Integer isIgnored,
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}