package com.ruanzh.dev.template;

/**
 * 模板工具类
 * 提供模板中使用的共享方法，兼容MyBatis-Flex的StringUtil类
 *
 * @author ruanzh
 * @since 1.0
 */
public class TemplateUtils {
    
    /**
     * 处理列注释，去掉冒号后的内容，并转义单引号
     * 
     * @param comment 原始注释
     * @return 处理后的注释
     */
    public static String processColumnComment(String comment) {
        if (comment != null) {
            // 处理中文冒号
            if (comment.contains("：")) {
                comment = comment.substring(0, comment.indexOf("："));
            }
            // 处理英文冒号
            if (comment.contains(":")) {
                comment = comment.substring(0, comment.indexOf(":"));
            }
            // 转义单引号，避免在JavaScript字符串中出现语法错误
            comment = comment.replace("'", "\\'");
        }
        return comment;
    }
    
    /**
     * 首字母小写
     * 
     * @param str 原始字符串
     * @return 首字母小写的字符串
     */
    public static String lowerFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }
    
    /**
     * 首字母小写 - 兼容MyBatis-Flex模板中的方法名
     * 
     * @param str 原始字符串
     * @return 首字母小写的字符串
     */
    public static String firstCharToLowerCase(String str) {
        return lowerFirst(str);
    }
    
    /**
     * 首字母大写
     * 
     * @param str 原始字符串
     * @return 首字母大写的字符串
     */
    public static String upperFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }
    
    /**
     * 首字母大写 - 兼容MyBatis-Flex模板中的方法名
     * 
     * @param str 原始字符串
     * @return 首字母大写的字符串
     */
    public static String firstCharToUpperCase(String str) {
        return upperFirst(str);
    }
    
    /**
     * 检查字符串是否有内容
     * 
     * @param str 字符串
     * @return 是否有内容
     */
    public static boolean hasText(String str) {
        return str != null && !str.trim().isEmpty();
    }
    
    /**
     * 检查字符串是否为空或null
     * 
     * @param str 字符串
     * @return 是否为空
     */
    public static boolean isEmpty(String str) {
        return str == null || str.isEmpty();
    }
    
    /**
     * 检查字符串是否不为空
     * 
     * @param str 字符串
     * @return 是否不为空
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }
    
    /**
     * 检查字符串是否为空白
     * 
     * @param str 字符串
     * @return 是否为空白
     */
    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }
    
    /**
     * 检查字符串是否不为空白
     * 
     * @param str 字符串
     * @return 是否不为空白
     */
    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }
    
    /**
     * 驼峰转下划线
     * 
     * @param str 驼峰字符串
     * @return 下划线字符串
     */
    public static String camelToUnderline(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    result.append('_');
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
    
    /**
     * 下划线转驼峰
     * 
     * @param str 下划线字符串
     * @return 驼峰字符串
     */
    public static String underlineToCamel(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        StringBuilder result = new StringBuilder();
        boolean nextUpper = false;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '_') {
                nextUpper = true;
            } else {
                if (nextUpper) {
                    result.append(Character.toUpperCase(c));
                    nextUpper = false;
                } else {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }
}