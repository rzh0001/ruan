package com.ruanzh.dev.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 开发工具字段配置表视图对象
 * 用于返回字段配置信息给前端
 *
 * @author ruanzh
 * @since 1.0
 */
public record DevColumnConfigVO(
    /** 主键ID */
    @Schema(description = "主键ID")
    UUID id,
    
    /** 配置ID */
    @Schema(description = "配置ID")
    UUID configId,
    
    /** 数据库字段名 */
    @Schema(description = "数据库字段名")
    String columnName,
    
    /** 数据库字段类型 */
    @Schema(description = "数据库字段类型")
    String columnType,
    
    /** 字段长度 */
    @Schema(description = "字段长度")
    Integer columnLength,
    
    /** 是否可为空：0-否 1-是 */
    @Schema(description = "是否可为空：0-否 1-是")
    Integer isNullable,
    
    /** 默认值 */
    @Schema(description = "默认值")
    String columnDefault,
    
    /** 字段注释 */
    @Schema(description = "字段注释")
    String columnComment,
    
    /** 是否主键：0-否 1-是 */
    @Schema(description = "是否主键：0-否 1-是")
    Integer isPrimaryKey,
    
    /** Java字段名 */
    @Schema(description = "Java字段名")
    String javaFieldName,
    
    /** Java类型 */
    @Schema(description = "Java类型")
    String javaType,
    
    /** 字段显示名称 */
    @Schema(description = "字段显示名称")
    String fieldLabel,
    
    /** 字段描述 */
    @Schema(description = "字段描述")
    String fieldDescription,
    
    /** 排序 */
    @Schema(description = "排序")
    Integer sortOrder,
    
    /** 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox */
    @Schema(description = "表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox")
    String formType,
    
    /** 是否必填：0-否 1-是 */
    @Schema(description = "是否必填：0-否 1-是")
    Integer isRequired,
    
    /** 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑 */
    @Schema(description = "是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑")
    Integer isEditable,
    
    /** 占位符 */
    @Schema(description = "占位符")
    String placeholder,
    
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
    
    /** 是否查询字段：0-否 1-是 */
    @Schema(description = "是否查询字段：0-否 1-是")
    Integer isQueryField,
    
    /** 查询类型：eq,ne,like,gt,ge,lt,le,in,between */
    @Schema(description = "查询类型：eq,ne,like,gt,ge,lt,le,in,between")
    String queryType,
    
    /** 是否在列表显示：0-否 1-是 */
    @Schema(description = "是否在列表显示：0-否 1-是")
    Integer isListShow,
    
    /** 列表列宽度 */
    @Schema(description = "列表列宽度")
    Integer listWidth,
    
    /** 是否可排序：0-否 1-是 */
    @Schema(description = "是否可排序：0-否 1-是")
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
     * 获取表单类型描述
     */
    public String getFormTypeDesc() {
        return switch (formType) {
            case "input" -> "输入框";
            case "select" -> "选择框";
            case "textarea" -> "文本域";
            case "date" -> "日期选择";
            case "datetime" -> "日期时间选择";
            case "number" -> "数字输入";
            case "switch" -> "开关";
            case "radio" -> "单选框";
            case "checkbox" -> "复选框";
            default -> "未知";
        };
    }
    
    /**
     * 获取查询类型描述
     */
    public String getQueryTypeDesc() {
        return switch (queryType) {
            case "eq" -> "等于";
            case "ne" -> "不等于";
            case "like" -> "模糊查询";
            case "gt" -> "大于";
            case "ge" -> "大于等于";
            case "lt" -> "小于";
            case "le" -> "小于等于";
            case "in" -> "包含";
            case "between" -> "范围查询";
            default -> "未知";
        };
    }
    
    /**
     * 检查是否为主键字段
     */
    public boolean isPrimaryKeyField() {
        return isPrimaryKey != null && isPrimaryKey == 1;
    }
    
    /**
     * 检查是否为必填字段
     */
    public boolean isRequiredField() {
        return isRequired != null && isRequired == 1;
    }
    
    /**
     * 检查是否为查询字段
     */
    public boolean isQueryFieldEnabled() {
        return isQueryField != null && isQueryField == 1;
    }
    
    /**
     * 检查是否在列表中显示
     */
    public boolean isListShowEnabled() {
        return isListShow != null && isListShow == 1;
    }
}