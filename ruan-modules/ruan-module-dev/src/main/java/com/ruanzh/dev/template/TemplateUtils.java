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
        
        switch (javaType.toLowerCase()) {
            case "string":
                return "string";
            case "integer":
            case "int":
            case "long":
            case "double":
            case "float":
            case "bigdecimal":
                return "number";
            case "boolean":
                return "boolean";
            case "date":
            case "datetime":
            case "localdatetime":
            case "localdate":
            case "timestamp":
                return "string"; // 前端通常用字符串处理日期
            default:
                return "any";
        }
    }
    
    /**
     * 生成Zod验证规则
     * 
     * @param field 字段配置对象
     * @return Zod验证规则字符串
     */
    public static String generateZodValidation(Object field) {
        if (field == null) {
            return "z.string().optional()";
        }
        
        // 如果是Map类型（测试数据）
        if (field instanceof java.util.Map) {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> fieldMap = (java.util.Map<String, Object>) field;
            return generateZodValidationFromMap(fieldMap);
        }
        
        // 如果是DevColumnConfig对象
        try {
            // 使用反射获取字段属性
            Class<?> fieldClass = field.getClass();
            
            String formType = getFieldValue(field, "formType", String.class);
            String javaType = getFieldValue(field, "javaType", String.class);
            Integer isRequired = getFieldValue(field, "isRequired", Integer.class);
            Integer minLength = getFieldValue(field, "minLength", Integer.class);
            Integer maxLength = getFieldValue(field, "maxLength", Integer.class);
            Integer minValue = getFieldValue(field, "minValue", Integer.class);
            Integer maxValue = getFieldValue(field, "maxValue", Integer.class);
            String regexPattern = getFieldValue(field, "regexPattern", String.class);
            
            return generateZodValidationByType(formType, javaType, isRequired, minLength, maxLength, minValue, maxValue, regexPattern);
            
        } catch (Exception e) {
            // 如果反射失败，返回默认验证
            return "z.string().optional()";
        }
    }
    
    /**
     * 从Map生成Zod验证规则（用于测试数据）
     */
    private static String generateZodValidationFromMap(java.util.Map<String, Object> fieldMap) {
        String formType = (String) fieldMap.get("formType");
        String javaType = (String) fieldMap.get("javaType");
        Integer isRequired = (Integer) fieldMap.get("isRequired");
        Integer minLength = (Integer) fieldMap.get("minLength");
        Integer maxLength = (Integer) fieldMap.get("maxLength");
        Integer minValue = (Integer) fieldMap.get("minValue");
        Integer maxValue = (Integer) fieldMap.get("maxValue");
        String regexPattern = (String) fieldMap.get("regexPattern");
        
        return generateZodValidationByType(formType, javaType, isRequired, minLength, maxLength, minValue, maxValue, regexPattern);
    }
    
    /**
     * 根据字段类型生成Zod验证规则
     */
    private static String generateZodValidationByType(String formType, String javaType, Integer isRequired, 
                                                     Integer minLength, Integer maxLength, Integer minValue, Integer maxValue, String regexPattern) {
        StringBuilder validation = new StringBuilder();
        
        // 根据表单类型确定基础验证类型
        switch (formType != null ? formType : "input") {
            case "number":
                validation.append("z.number()");
                if (minValue != null) {
                    validation.append(".min(").append(minValue).append(", '最小值为").append(minValue).append("')");
                }
                if (maxValue != null) {
                    validation.append(".max(").append(maxValue).append(", '最大值为").append(maxValue).append("')");
                }
                break;
                
            case "email":
                validation.append("z.string().email('请输入有效的邮箱地址')");
                break;
                
            case "phone":
                validation.append("z.string().regex(/^1[3-9]\\d{9}$/, '请输入有效的手机号码')");
                break;
                
            case "password":
                validation.append("z.string()");
                if (minLength != null && minLength > 0) {
                    validation.append(".min(").append(minLength).append(", '密码长度至少").append(minLength).append("位')");
                } else {
                    validation.append(".min(6, '密码长度至少6位')");
                }
                if (maxLength != null) {
                    validation.append(".max(").append(maxLength).append(", '密码长度不能超过").append(maxLength).append("位')");
                }
                break;
                
            case "switch":
                validation.append("z.boolean()");
                break;
                
            case "date":
            case "datetime":
                validation.append("z.string()");
                break;
                
            case "textarea":
            case "select":
            case "input":
            default:
                validation.append("z.string()");
                
                // 添加长度验证
                if (minLength != null && minLength > 0) {
                    validation.append(".min(").append(minLength).append(", '长度至少").append(minLength).append("位')");
                }
                if (maxLength != null) {
                    validation.append(".max(").append(maxLength).append(", '长度不能超过").append(maxLength).append("位')");
                }
                
                // 添加正则验证
                if (regexPattern != null && !regexPattern.trim().isEmpty()) {
                    validation.append(".regex(/").append(regexPattern).append("/, '格式不正确')");
                }
                break;
        }
        
        // 处理必填验证
        if (isRequired != null && isRequired == 1) {
            if (validation.toString().contains("z.string()")) {
                validation.append(".min(1, '不能为空')");
            }
        } else {
            validation.append(".optional()");
        }
        
        return validation.toString();
    }
    
    /**
     * 使用反射获取字段值
     */
    @SuppressWarnings("unchecked")
    private static <T> T getFieldValue(Object obj, String fieldName, Class<T> type) {
        try {
            Class<?> clazz = obj.getClass();
            
            // 尝试getter方法
            String getterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
            try {
                java.lang.reflect.Method getter = clazz.getMethod(getterName);
                Object value = getter.invoke(obj);
                return type.isInstance(value) ? (T) value : null;
            } catch (Exception e) {
                // getter方法不存在，尝试字段直接访问
            }
            
            // 尝试直接字段访问
            try {
                java.lang.reflect.Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                Object value = field.get(obj);
                return type.isInstance(value) ? (T) value : null;
            } catch (Exception e) {
                // 字段不存在
            }
            
            return null;
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 获取字段的默认值
     * 
     * @param field 字段配置对象
     * @return 默认值字符串
     */
    public static String getDefaultValue(Object field) {
        if (field == null) {
            return "''";
        }
        
        // 如果是Map类型（测试数据）
        if (field instanceof java.util.Map) {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> fieldMap = (java.util.Map<String, Object>) field;
            return getDefaultValueFromMap(fieldMap);
        }
        
        // 如果是DevColumnConfig对象
        try {
            String formType = getFieldValue(field, "formType", String.class);
            String javaType = getFieldValue(field, "javaType", String.class);
            String columnDefault = getFieldValue(field, "columnDefault", String.class);
            
            return getDefaultValueByType(formType, javaType, columnDefault);
            
        } catch (Exception e) {
            return "''";
        }
    }
    
    /**
     * 从Map获取默认值（用于测试数据）
     */
    private static String getDefaultValueFromMap(java.util.Map<String, Object> fieldMap) {
        String formType = (String) fieldMap.get("formType");
        String javaType = (String) fieldMap.get("javaType");
        String columnDefault = (String) fieldMap.get("columnDefault");
        
        return getDefaultValueByType(formType, javaType, columnDefault);
    }
    
    /**
     * 根据字段类型获取默认值
     */
    private static String getDefaultValueByType(String formType, String javaType, String columnDefault) {
        // 如果有数据库默认值，优先使用
        if (columnDefault != null && !columnDefault.trim().isEmpty() && !"null".equalsIgnoreCase(columnDefault)) {
            // 根据Java类型格式化默认值
            if ("String".equals(javaType)) {
                return "'" + columnDefault + "'";
            } else if ("Integer".equals(javaType) || "Long".equals(javaType) || "BigDecimal".equals(javaType)) {
                return columnDefault;
            } else if ("Boolean".equals(javaType)) {
                return "true".equalsIgnoreCase(columnDefault) ? "true" : "false";
            }
        }
        
        // 根据表单类型返回默认值
        switch (formType != null ? formType : "input") {
            case "number":
                return "0";
            case "switch":
                return "false";
            case "email":
                return "''";
            case "phone":
                return "''";
            case "password":
                return "''";
            case "date":
            case "datetime":
                return "''";
            case "textarea":
            case "select":
            case "input":
            default:
                return "''";
        }
    }
    
    /**
     * 获取显示字段名（用于删除确认等场景）
     * 
     * @return 显示字段名
     */
    public static String getDisplayField() {
        // 通常使用name字段作为显示字段
        return "name";
    }
}