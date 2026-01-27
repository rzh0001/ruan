package com.ruanzh.dev.util;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.DevColumnConfig;

/**
 * 模板工具类
 * 提供模板渲染时需要的工具方法
 *
 * @author ruanzh
 * @since 1.0
 */
public class TemplateUtils {

    /**
     * 将Java类型映射为TypeScript类型
     *
     * @param javaType Java类型
     * @return TypeScript类型
     */
    public static String mapJavaTypeToTS(String javaType) {
        if (javaType == null) {
            return "any";
        }

        return switch (javaType) {
            case "String" -> "string";
            case "Integer", "Long", "Double", "Float", "BigDecimal" -> "number";
            case "Boolean" -> "boolean";
            case "LocalDate", "LocalDateTime", "LocalTime" -> "string";
            default -> "any";
        };
    }

    /**
     * 生成Zod验证规则
     *
     * @param column 列配置对象
     * @return Zod验证规则
     */
    public static String generateZodValidation(Object column) {
        if (!(column instanceof DevColumnConfig)) {
            return "z.any()";
        }

        DevColumnConfig config = (DevColumnConfig) column;
        String javaType = config.getJavaType();
        boolean isRequired = config.getIsRequired() == 1;

        String validation = switch (javaType) {
            case "String" -> {
                if (StrUtil.isNotBlank(config.getDictCode())) {
                    yield "z.string()";
                } else if ("email".equals(config.getFormType())) {
                    yield "z.string().email()";
                } else {
                    yield "z.string()";
                }
            }
            case "Integer", "Long" -> "z.number().int()";
            case "Double", "Float", "BigDecimal" -> "z.number()";
            case "Boolean" -> "z.boolean()";
            case "LocalDate" -> "z.string().date()";
            case "LocalDateTime" -> "z.string().datetime()";
            default -> "z.any()";
        };

        if (!isRequired) {
            validation += ".optional()";
        }

        return validation;
    }

    /**
     * 获取字段的默认值
     *
     * @param column 列配置对象
     * @return 默认值
     */
    public static String getDefaultValue(Object column) {
        if (!(column instanceof DevColumnConfig)) {
            return "undefined";
        }

        DevColumnConfig config = (DevColumnConfig) column;
        String javaType = config.getJavaType();

        return switch (javaType) {
            case "String" -> "''";
            case "Integer", "Long", "Double", "Float", "BigDecimal" -> "0";
            case "Boolean" -> "false";
            default -> "undefined";
        };
    }

    /**
     * 获取显示字段名
     * 通常用于树形结构的显示字段
     *
     * @return 显示字段名
     */
    public static String getDisplayField() {
        return "name";
    }

    /**
     * 首字母小写
     *
     * @param str 字符串
     * @return 首字母小写的字符串
     */
    public String lowerFirst(String str) {
        return StrUtil.lowerFirst(str);
    }

    /**
     * 首字母小写（模板中使用的别名方法）
     *
     * @param str 字符串
     * @return 首字母小写的字符串
     */
    public String firstCharToLowerCase(String str) {
        return StrUtil.lowerFirst(str);
    }

    /**
     * 首字母大写
     *
     * @param str 字符串
     * @return 首字母大写的字符串
     */
    public String upperFirst(String str) {
        return StrUtil.upperFirst(str);
    }

    /**
     * 首字母大写（模板中使用的别名方法）
     *
     * @param str 字符串
     * @return 首字母大写的字符串
     */
    public String firstCharToUpperCase(String str) {
        return StrUtil.upperFirst(str);
    }

    /**
     * 驼峰转下划线
     *
     * @param str 驼峰字符串
     * @return 下划线字符串
     */
    public String camelToUnderline(String str) {
        return StrUtil.toUnderlineCase(str);
    }

    /**
     * 判断字符串是否有内容
     *
     * @param str 字符串
     * @return 是否有内容
     */
    public boolean hasText(String str) {
        return StrUtil.isNotBlank(str);
    }

    /**
     * 判断字符串是否为空
     *
     * @param str 字符串
     * @return 是否为空
     */
    public boolean isEmpty(String str) {
        return StrUtil.isBlank(str);
    }

    /**
     * 获取前端搜索字段的控件类型
     *
     * @param column 列配置对象
     * @return 前端控件类型
     */
    public static String getSearchFieldType(Object column) {
        if (!(column instanceof DevColumnConfig)) {
            return "input";
        }

        DevColumnConfig config = (DevColumnConfig) column;
        
        // 如果有字典代码，使用select控件
        if (StrUtil.isNotBlank(config.getDictCode())) {
            return "select";
        }
        
        // 根据Java类型确定控件类型
        String javaType = config.getJavaType();
        return switch (javaType) {
            case "Integer", "Long", "Double", "Float", "BigDecimal" -> "number";
            case "LocalDate" -> "date";
            case "LocalDateTime" -> "datetime";
            case "Boolean" -> "select"; // 布尔值使用选择框
            default -> "input"; // 默认使用输入框
        };
    }

    /**
     * 处理列注释
     * 清理和格式化数据库列注释
     *
     * @param comment 原始注释
     * @return 处理后的注释
     */
    public String processColumnComment(String comment) {
        if (StrUtil.isBlank(comment)) {
            return "";
        }
        
        // 移除可能的换行符和多余空格
        String processed = comment.trim().replaceAll("\\s+", " ");
        
        // 如果注释包含冒号，只取冒号前的部分作为简短描述
        int colonIndex = processed.indexOf("：");
        if (colonIndex == -1) {
            colonIndex = processed.indexOf(":");
        }
        
        if (colonIndex > 0) {
            processed = processed.substring(0, colonIndex).trim();
        }
        
        return processed;
    }
}