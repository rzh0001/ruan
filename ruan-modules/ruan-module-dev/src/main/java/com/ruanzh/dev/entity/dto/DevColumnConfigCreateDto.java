package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruanzh.dev.entity.DevColumnConfig;

import java.math.BigDecimal;

/**
 * DevColumnConfigCreateDto 开发工具字段配置创建请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevColumnConfigCreateDto(
        /* 配置ID */
        @NotNull(message = "配置ID不能为空")
        @Schema(description = "配置ID")
        Long configId,
        /* 数据库字段名 */
        @NotBlank(message = "数据库字段名不能为空")
        @Size(max = 100, message = "数据库字段名长度不能超过100个字符")
        @Schema(description = "数据库字段名")
        String columnName,
        /* 数据库字段类型 */
        @NotBlank(message = "数据库字段类型不能为空")
        @Size(max = 100, message = "数据库字段类型长度不能超过100个字符")
        @Schema(description = "数据库字段类型")
        String columnType,
        /* 字段长度 */
        @Schema(description = "字段长度")
        Integer columnLength,
        /* 是否可为空：0-否 1-是 */
        @NotNull(message = "是否可为空标识不能为空")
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
        @NotBlank(message = "Java字段名不能为空")
        @Size(max = 100, message = "Java字段名长度不能超过100个字符")
        @Schema(description = "Java字段名")
        String javaFieldName,
        /* Java类型 */
        @NotBlank(message = "Java类型不能为空")
        @Size(max = 100, message = "Java类型长度不能超过100个字符")
        @Schema(description = "Java类型")
        String javaType,
        /* 字段显示名称 */
        @NotBlank(message = "字段显示名称不能为空")
        @Size(max = 100, message = "字段显示名称长度不能超过100个字符")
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
        /* 是否只读：0-否 1-是 */
        @Schema(description = "是否只读：0-否 1-是")
        Integer isReadonly,
        /* 占位符 */
        @Size(max = 200)
        @Schema(description = "占位符")
        String placeholder,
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
        String optionValueField
) {
    
    /**
     * 转换为实体对象
     * 
     * @return DevColumnConfig实体
     */
    public DevColumnConfig toEntity() {
        DevColumnConfig entity = new DevColumnConfig();
        entity.setConfigId(this.configId());
        entity.setColumnName(this.columnName());
        entity.setColumnType(this.columnType());
        entity.setColumnLength(this.columnLength());
        entity.setIsNullable(this.isNullable());
        entity.setColumnDefault(this.columnDefault());
        entity.setColumnComment(this.columnComment());
        entity.setIsPrimaryKey(this.isPrimaryKey());
        entity.setJavaFieldName(this.javaFieldName());
        entity.setJavaType(this.javaType());
        entity.setFieldLabel(this.fieldLabel());
        entity.setFieldDescription(this.fieldDescription());
        entity.setSortOrder(this.sortOrder());
        entity.setFormType(this.formType());
        entity.setIsRequired(this.isRequired());
        entity.setIsReadonly(this.isReadonly());
        entity.setPlaceholder(this.placeholder());
        entity.setMinLength(this.minLength());
        entity.setMaxLength(this.maxLength());
        entity.setMinValue(this.minValue());
        entity.setMaxValue(this.maxValue());
        entity.setRegexPattern(this.regexPattern());
        entity.setValidationMessage(this.validationMessage());
        entity.setIsQueryField(this.isQueryField());
        entity.setQueryType(this.queryType());
        entity.setIsListShow(this.isListShow());
        entity.setListWidth(this.listWidth());
        entity.setIsSortable(this.isSortable());
        entity.setDictCode(this.dictCode());
        entity.setCustomOptions(this.customOptions());
        entity.setOptionsApiUrl(this.optionsApiUrl());
        entity.setOptionLabelField(this.optionLabelField());
        entity.setOptionValueField(this.optionValueField());
        return entity;
    }
}