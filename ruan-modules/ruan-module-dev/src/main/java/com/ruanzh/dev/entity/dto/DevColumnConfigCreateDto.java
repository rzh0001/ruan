package com.ruanzh.dev.entity.dto;

import com.ruanzh.dev.entity.DevColumnConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 字段配置创建DTO
 * 用于创建字段配置
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevColumnConfigCreateDto(
    /** 数据库字段名 */
    @Schema(description = "数据库字段名")
    @NotBlank(message = "字段名不能为空")
    String columnName,
    
    /** 数据库字段类型 */
    @Schema(description = "数据库字段类型")
    @NotBlank(message = "字段类型不能为空")
    String columnType,
    
    /** 字段长度 */
    @Schema(description = "字段长度")
    Integer columnLength,
    
    /** 是否可为空 */
    @Schema(description = "是否可为空")
    @NotNull(message = "是否可为空不能为空")
    Boolean isNullable,
    
    /** 默认值 */
    @Schema(description = "默认值")
    String columnDefault,
    
    /** 字段注释 */
    @Schema(description = "字段注释")
    String columnComment,
    
    /** 是否主键 */
    @Schema(description = "是否主键")
    @NotNull(message = "是否主键不能为空")
    Boolean isPrimaryKey,
    
    /** Java字段名 */
    @Schema(description = "Java字段名")
    @NotBlank(message = "Java字段名不能为空")
    String javaFieldName,
    
    /** Java类型 */
    @Schema(description = "Java类型")
    @NotBlank(message = "Java类型不能为空")
    String javaType,
    
    /** 字段显示名称 */
    @Schema(description = "字段显示名称")
    @NotBlank(message = "字段显示名称不能为空")
    String fieldLabel,
    
    /** 字段描述 */
    @Schema(description = "字段描述")
    String fieldDescription,
    
    /** 排序 */
    @Schema(description = "排序")
    @NotNull(message = "排序不能为空")
    Integer sortOrder,
    
    /** 表单类型 */
    @Schema(description = "表单类型")
    @NotBlank(message = "表单类型不能为空")
    String formType,
    
    /** 是否必填 */
    @Schema(description = "是否必填")
    @NotNull(message = "是否必填不能为空")
    Boolean isRequired,
    
    /** 是否只读 */
    @Schema(description = "是否只读")
    @NotNull(message = "是否只读不能为空")
    Boolean isReadonly,
    
    /** 最小长度 */
    @Schema(description = "最小长度")
    Integer minLength,
    
    /** 最大长度 */
    @Schema(description = "最大长度")
    Integer maxLength,
    
    /** 最小值 */
    @Schema(description = "最小值")
    BigDecimal minValue,
    
    /** 最大值 */
    @Schema(description = "最大值")
    BigDecimal maxValue,
    
    /** 正则表达式 */
    @Schema(description = "正则表达式")
    String regexPattern,
    
    /** 验证失败消息 */
    @Schema(description = "验证失败消息")
    String validationMessage,
    
    /** 是否查询字段 */
    @Schema(description = "是否查询字段")
    @NotNull(message = "是否查询字段不能为空")
    Boolean isQueryField,
    
    /** 查询类型 */
    @Schema(description = "查询类型")
    @NotBlank(message = "查询类型不能为空")
    String queryType,
    
    /** 是否在列表显示 */
    @Schema(description = "是否在列表显示")
    @NotNull(message = "是否在列表显示不能为空")
    Boolean isListShow,
    
    /** 列表列宽度 */
    @Schema(description = "列表列宽度")
    Integer listWidth,
    
    /** 是否可排序 */
    @Schema(description = "是否可排序")
    @NotNull(message = "是否可排序不能为空")
    Boolean isSortable,
    
    /** 数据字典编码 */
    @Schema(description = "数据字典编码")
    String dictCode,
    
    /** 自定义选项JSON */
    @Schema(description = "自定义选项JSON")
    String customOptions,
    
    /** 选项数据API地址 */
    @Schema(description = "选项数据API地址")
    String optionsApiUrl,
    
    /** 选项标签字段 */
    @Schema(description = "选项标签字段")
    String optionLabelField,
    
    /** 选项值字段 */
    @Schema(description = "选项值字段")
    String optionValueField,
    
    /** 是否忽略字段 */
    @Schema(description = "是否忽略字段（用于@JsonIgnore）")
    @NotNull(message = "是否忽略字段不能为空")
    Boolean isIgnored
) {
    
    /**
     * 转换为实体对象
     * 
     * @return DevColumnConfig实体
     */
    public DevColumnConfig toEntity() {
        DevColumnConfig entity = new DevColumnConfig();
        entity.setColumnName(this.columnName);
        entity.setColumnType(this.columnType);
        entity.setColumnLength(this.columnLength);
        entity.setIsNullable(this.isNullable ? 1 : 0);
        entity.setColumnDefault(this.columnDefault);
        entity.setColumnComment(this.columnComment);
        entity.setIsPrimaryKey(this.isPrimaryKey ? 1 : 0);
        entity.setJavaFieldName(this.javaFieldName);
        entity.setJavaType(this.javaType);
        entity.setFieldLabel(this.fieldLabel);
        entity.setFieldDescription(this.fieldDescription);
        entity.setSortOrder(this.sortOrder);
        entity.setFormType(this.formType);
        entity.setIsRequired(this.isRequired ? 1 : 0);
        entity.setIsReadonly(this.isReadonly ? 1 : 0);
        entity.setMinLength(this.minLength);
        entity.setMaxLength(this.maxLength);
        entity.setMinValue(this.minValue);
        entity.setMaxValue(this.maxValue);
        entity.setRegexPattern(this.regexPattern);
        entity.setValidationMessage(this.validationMessage);
        entity.setIsQueryField(this.isQueryField ? 1 : 0);
        entity.setQueryType(this.queryType);
        entity.setIsListShow(this.isListShow ? 1 : 0);
        entity.setListWidth(this.listWidth);
        entity.setIsSortable(this.isSortable ? 1 : 0);
        entity.setDictCode(this.dictCode);
        entity.setCustomOptions(this.customOptions);
        entity.setOptionsApiUrl(this.optionsApiUrl);
        entity.setOptionLabelField(this.optionLabelField);
        entity.setOptionValueField(this.optionValueField);
        entity.setIsIgnored(this.isIgnored ? 1 : 0);
        return entity;
    }
}