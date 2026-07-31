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

        StringBuilder validation = new StringBuilder();

        // 基础类型验证
        switch (javaType) {
            case "String" -> {
                if (StrUtil.isNotBlank(config.getDictCode())) {
                    validation.append("z.string()");
                } else if ("email".equals(config.getFormType())) {
                    if (isRequired) {
                        validation.append("z.string().email('请输入有效的邮箱地址')");
                        // 邮箱字段的长度验证
                        if (config.getMinLength() != null && config.getMaxLength() != null) {
                            validation.append(".min(").append(config.getMinLength())
                                     .append(", '长度不能少于").append(config.getMinLength()).append("个字符')")
                                     .append(".max(").append(config.getMaxLength())
                                     .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                        } else if (config.getMinLength() != null) {
                            validation.append(".min(").append(config.getMinLength())
                                     .append(", '长度不能少于").append(config.getMinLength()).append("个字符')");
                        } else if (config.getMaxLength() != null) {
                            validation.append(".max(").append(config.getMaxLength())
                                     .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                        }
                    } else {
                        // 非必填邮箱字段，需要特殊处理长度验证
                        StringBuilder emailValidation = new StringBuilder("z.string().email('请输入有效的邮箱地址')");
                        if (config.getMinLength() != null && config.getMaxLength() != null) {
                            emailValidation.append(".min(").append(config.getMinLength())
                                         .append(", '长度不能少于").append(config.getMinLength()).append("个字符')")
                                         .append(".max(").append(config.getMaxLength())
                                         .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                        } else if (config.getMinLength() != null) {
                            emailValidation.append(".min(").append(config.getMinLength())
                                         .append(", '长度不能少于").append(config.getMinLength()).append("个字符')");
                        } else if (config.getMaxLength() != null) {
                            emailValidation.append(".max(").append(config.getMaxLength())
                                         .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                        }
                        validation.append("z.union([").append(emailValidation).append(", z.literal('')])");
                    }
                    // 邮箱字段已经处理了长度验证，跳过后面的通用长度验证
                } else if ("icon".equals(config.getFormType())) {
                    validation.append("z.string()");
                } else if ("image".equals(config.getFormType())) {
                    validation.append("z.string().url('请输入有效的图片URL').optional().or(z.literal(''))");
                } else if ("color".equals(config.getFormType())) {
                    validation.append("z.string().regex(/^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$/, '请输入有效的颜色值（如：#FF0000）')");
                } else {
                    validation.append("z.string()");
                }
                
                // 字符串长度验证（邮箱和颜色字段已经处理过，跳过）
                if (!"email".equals(config.getFormType()) && !"color".equals(config.getFormType())) {
                    if (config.getMinLength() != null && config.getMaxLength() != null) {
                        validation.append(".min(").append(config.getMinLength())
                                 .append(", '长度不能少于").append(config.getMinLength()).append("个字符')")
                                 .append(".max(").append(config.getMaxLength())
                                 .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                    } else if (config.getMinLength() != null) {
                        validation.append(".min(").append(config.getMinLength())
                                 .append(", '长度不能少于").append(config.getMinLength()).append("个字符')");
                    } else if (config.getMaxLength() != null) {
                        validation.append(".max(").append(config.getMaxLength())
                                 .append(", '长度不能超过").append(config.getMaxLength()).append("个字符')");
                    }
                }
                
                // 正则表达式验证
                if (StrUtil.isNotBlank(config.getRegexPattern())) {
                    String message = StrUtil.isNotBlank(config.getValidationMessage()) 
                        ? config.getValidationMessage() 
                        : "格式不正确";
                    validation.append(".regex(/").append(config.getRegexPattern()).append("/, '").append(message).append("')");
                }
            }
            case "Integer", "Long" -> {
                // 特殊处理：checkbox/switch 类型使用 0/1 表示
                if ("checkbox".equals(config.getFormType()) || "switch".equals(config.getFormType())) {
                    validation.append("z.number().int().min(0).max(1)");
                } else {
                    validation.append("z.number().int('请输入整数')");
                    
                    // 数值范围验证
                    if (config.getMinValue() != null) {
                        validation.append(".min(").append(config.getMinValue())
                                 .append(", '值不能小于").append(config.getMinValue()).append("')");
                    }
                    if (config.getMaxValue() != null) {
                        validation.append(".max(").append(config.getMaxValue())
                                 .append(", '值不能大于").append(config.getMaxValue()).append("')");
                    }
                }
            }
            case "Double", "Float", "BigDecimal" -> {
                validation.append("z.number('请输入数字')");
                
                // 数值范围验证
                if (config.getMinValue() != null) {
                    validation.append(".min(").append(config.getMinValue())
                             .append(", '值不能小于").append(config.getMinValue()).append("')");
                }
                if (config.getMaxValue() != null) {
                    validation.append(".max(").append(config.getMaxValue())
                             .append(", '值不能大于").append(config.getMaxValue()).append("')");
                }
            }
            case "Boolean" -> validation.append("z.boolean()");
            case "LocalDate" -> validation.append("z.string().date('请输入有效的日期')");
            case "LocalDateTime" -> validation.append("z.string().datetime('请输入有效的日期时间')");
            default -> validation.append("z.any()");
        }

        // 必填验证
        if (!isRequired) {
            validation.append(".optional()");
        } else {
            // 为必填字段添加非空验证消息
            if ("String".equals(javaType)) {
                validation.append(".min(1, '").append(config.getFieldLabel()).append("不能为空')");
            }
        }

        return validation.toString();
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
        String columnDefault = config.getColumnDefault();

        // 优先使用配置的默认值
        if (columnDefault != null && !columnDefault.trim().isEmpty()) {
            // 根据Java类型格式化默认值
            return switch (javaType) {
                case "String" -> "'" + columnDefault + "'";
                case "Integer", "Long" -> {
                    try {
                        Long.parseLong(columnDefault);
                        yield columnDefault;
                    } catch (NumberFormatException e) {
                        yield "0";
                    }
                }
                case "Double", "Float", "BigDecimal" -> {
                    try {
                        Double.parseDouble(columnDefault);
                        yield columnDefault;
                    } catch (NumberFormatException e) {
                        yield "0";
                    }
                }
                case "Boolean" -> {
                    if ("true".equalsIgnoreCase(columnDefault) || "1".equals(columnDefault)) {
                        yield "true";
                    } else if ("false".equalsIgnoreCase(columnDefault) || "0".equals(columnDefault)) {
                        yield "false";
                    } else {
                        yield "false";
                    }
                }
                default -> "'" + columnDefault + "'";
            };
        }

        // 如果没有配置默认值，使用类型默认值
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
     * 驼峰转短横线（kebab-case）
     * 例如: sysAccountRole → sys-account-role
     *
     * @param str 驼峰字符串
     * @return kebab-case 字符串
     */
    public String camelToKebab(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase();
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
            return "text";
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
            default -> "text"; // 默认使用文本输入框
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