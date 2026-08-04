package com.ruanzh.dev.entity.dto;
import java.util.UUID;

import com.ruanzh.dev.entity.DevColumnConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 字段配置创建DTO
 * 用于创建新的字段配置
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevColumnConfigCreateDto(
    /** 配置ID */
    @Schema(description = "配置ID")
    @NotNull(message = "配置ID不能为空")
    UUID configId,
    
    /** 数据库字段名 */
    @Schema(description = "数据库字段名")
    @NotBlank(message = "数据库字段名不能为空")
    String columnName,
    
    /** 数据库字段类型 */
    @Schema(description = "数据库字段类型")
    @NotBlank(message = "数据库字段类型不能为空")
    String columnType,
    
    /** 字段长度 */
    @Schema(description = "字段长度")
    Integer columnLength,
    
    /** 是否可为空 */
    @Schema(description = "是否可为空")
    Integer isNullable,
    
    /** 默认值 */
    @Schema(description = "默认值")
    String columnDefault,
    
    /** 字段注释 */
    @Schema(description = "字段注释")
    String columnComment,
    
    /** 是否主键 */
    @Schema(description = "是否主键")
    Integer isPrimaryKey,
    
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
    Integer sortOrder,
    
    /** 表单类型 */
    @Schema(description = "表单类型")
    String formType,
    
    /** 是否必填 */
    @Schema(description = "是否必填")
    Integer isRequired,
    
    /** 是否可编辑 */
    @Schema(description = "是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑")
    Integer isEditable,
    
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
    Integer isQueryField,
    
    /** 查询类型 */
    @Schema(description = "查询类型")
    String queryType,
    
    /** 是否在列表显示 */
    @Schema(description = "是否在列表显示")
    Integer isListShow,
    
    /** 默认显示配置 */
    @Schema(description = "默认显示配置：0-否 1-是")
    Integer isDefaultShow,
    
    /** 列表列宽度 */
    @Schema(description = "列表列宽度")
    Integer listWidth,
    
    /** 是否可排序 */
    @Schema(description = "是否可排序")
    Integer isSortable,
    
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
    
    /** 是否忽略 */
    @Schema(description = "是否忽略：0-否 1-是（用于@JsonIgnore）")
    Integer isIgnored
) {
    
    /**
     * 转换为实体对象
     * 
     * @return DevColumnConfig实体
     */
    public DevColumnConfig toEntity() {
        DevColumnConfig entity = new DevColumnConfig();
        entity.setConfigId(this.configId);
        entity.setColumnName(this.columnName);
        entity.setColumnType(this.columnType);
        entity.setColumnLength(this.columnLength);
        entity.setIsNullable(this.isNullable);
        entity.setColumnDefault(this.columnDefault);
        entity.setColumnComment(this.columnComment);
        entity.setIsPrimaryKey(this.isPrimaryKey);
        entity.setJavaFieldName(this.javaFieldName);
        entity.setJavaType(this.javaType);
        entity.setFieldLabel(this.fieldLabel);
        entity.setFieldDescription(this.fieldDescription);
        entity.setSortOrder(this.sortOrder);
        entity.setFormType(this.formType);
        entity.setIsRequired(this.isRequired);
        entity.setIsEditable(this.isEditable);
        entity.setMinLength(this.minLength);
        entity.setMaxLength(this.maxLength);
        entity.setMinValue(this.minValue);
        entity.setMaxValue(this.maxValue);
        entity.setRegexPattern(this.regexPattern);
        entity.setValidationMessage(this.validationMessage);
        entity.setIsQueryField(this.isQueryField);
        entity.setQueryType(this.queryType);
        entity.setIsListShow(this.isListShow);
        entity.setIsDefaultShow(this.isDefaultShow);
        entity.setListWidth(this.listWidth);
        entity.setIsSortable(this.isSortable);
        entity.setDictCode(this.dictCode);
        entity.setCustomOptions(this.customOptions);
        entity.setOptionsApiUrl(this.optionsApiUrl);
        entity.setOptionLabelField(this.optionLabelField);
        entity.setOptionValueField(this.optionValueField);
        entity.setIsIgnored(this.isIgnored);
        return entity;
    }
}