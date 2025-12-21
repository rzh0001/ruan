package com.ruanzh.web.query;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.web.query.annotation.QueryConfig;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 查询条件构建器
 * 支持注解驱动的查询条件构建，默认创建时间倒序排序
 */
@Component
public class QueryBuilder {
    
    /** 字段映射缓存 */
    private static final Map<String, Map<String, QueryColumn>> FIELD_CACHE = new ConcurrentHashMap<>();
    
    /**
     * 构建查询条件
     */
    public <T> QueryWrapper processQuery(Object queryDto, Class<T> entityClass) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        if (queryDto == null) {
            return queryWrapper;
        }
        
        // 处理查询条件
        Field[] fields = queryDto.getClass().getDeclaredFields();
        for (Field field : fields) {
            String name = field.getName();
            if (name.equals("pageNum") || name.equals("pageSize") || 
                name.equals("orderBy") || name.equals("orderDirection")) {
                continue;
            }
            
            field.setAccessible(true);
            Object value;
            try {
                value = field.get(queryDto);
            } catch (IllegalAccessException e) {
                continue;
            }
            
            if (value == null || isEmpty(value)) {
                continue;
            }
            
            processFieldQuery(queryWrapper, field, value, entityClass);
        }
        
        // 处理排序
        processOrderBy(queryWrapper, queryDto, entityClass);
        
        return queryWrapper;
    }
    
    /**
     * 处理字段查询条件
     */
    private void processFieldQuery(QueryWrapper queryWrapper, Field field, Object value, Class<?> entityClass) {
        QueryConfig config = field.getAnnotation(QueryConfig.class);
        
        String fieldName = (config != null && !config.field().isEmpty()) 
                          ? config.field() 
                          : field.getName();
        
        QueryColumn column = getQueryColumn(fieldName, entityClass);
        if (column == null) {
            return;
        }
        
        QueryStrategy strategy = (config != null) ? config.strategy() : QueryStrategy.EQ;
        
        switch (strategy) {
            case EQ -> queryWrapper.and(column.eq(value));
            case LIKE -> queryWrapper.and(column.like(value));
            case RANGE -> processRangeQuery(queryWrapper, column, value);
            case BETWEEN -> processBetweenQuery(queryWrapper, column, value, field);
            case GT -> queryWrapper.and(column.gt(value));
            case GE -> queryWrapper.and(column.ge(value));
            case LT -> queryWrapper.and(column.lt(value));
            case LE -> queryWrapper.and(column.le(value));
            case IS_NULL -> {
                if (value instanceof Boolean boolValue && boolValue) {
                    queryWrapper.and(column.isNull());
                }
            }
            case IS_NOT_NULL -> {
                if (value instanceof Boolean boolValue && boolValue) {
                    queryWrapper.and(column.isNotNull());
                }
            }
        }
    }
    
    /**
     * 处理范围查询
     */
    private void processRangeQuery(QueryWrapper queryWrapper, QueryColumn column, Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) return;
        
        if (list.size() == 1) {
            queryWrapper.and(column.eq(list.get(0)));
        } else {
            queryWrapper.and(column.in(list));
        }
    }
    
    /**
     * 处理区间查询
     */
    private void processBetweenQuery(QueryWrapper queryWrapper, QueryColumn column, Object value, Field field) {
        if (!(value instanceof List<?> list) || list.isEmpty()) return;
        
        if (list.size() > 2) {
            throw new IllegalArgumentException("Between查询最多支持2个值: " + field.getName());
        }
        
        Object start = list.size() > 0 ? list.get(0) : null;
        Object end = list.size() > 1 ? list.get(1) : null;
        
        start = parseValueIfNeeded(start, field);
        end = parseValueIfNeeded(end, field);
        
        if (start != null && end != null) {
            queryWrapper.and(column.between(start, end));
        } else if (start != null) {
            queryWrapper.and(column.ge(start));
        } else if (end != null) {
            queryWrapper.and(column.le(end));
        }
    }
    
    /**
     * 智能值解析
     */
    private Object parseValueIfNeeded(Object value, Field field) {
        if (value == null || !(value instanceof String dateStr) || dateStr.trim().isEmpty()) {
            return value;
        }
        
        Class<?> fieldType = field.getType();
        if (LocalDateTime.class.isAssignableFrom(fieldType) || LocalDate.class.isAssignableFrom(fieldType)) {
            return parseDate(dateStr);
        }
        
        return value;
    }
    
    /**
     * 处理排序
     */
    private void processOrderBy(QueryWrapper queryWrapper, Object queryDto, Class<?> entityClass) {
        if (!(queryDto instanceof BaseQueryDto baseQuery)) {
            addDefaultOrder(queryWrapper, entityClass);
            return;
        }
        
        if (StringUtils.hasText(baseQuery.getOrderBy())) {
            QueryColumn orderColumn = getQueryColumn(baseQuery.getOrderBy(), entityClass);
            if (orderColumn != null) {
                if (baseQuery.isAsc()) {
                    queryWrapper.orderBy(orderColumn.asc());
                } else {
                    queryWrapper.orderBy(orderColumn.desc());
                }
            }
        } else {
            addDefaultOrder(queryWrapper, entityClass);
        }
    }
    
    /**
     * 添加默认排序：创建时间倒序，备用主键倒序
     */
    private void addDefaultOrder(QueryWrapper queryWrapper, Class<?> entityClass) {
        QueryColumn createdColumn = getQueryColumn("created", entityClass);
        if (createdColumn != null) {
            queryWrapper.orderBy(createdColumn.desc());
            return;
        }
        
        QueryColumn idColumn = getQueryColumn("id", entityClass);
        if (idColumn != null) {
            queryWrapper.orderBy(idColumn.desc());
        }
    }
    
    /**
     * 获取查询列
     */
    private QueryColumn getQueryColumn(String fieldName, Class<?> entityClass) {
        Map<String, QueryColumn> fieldMap = FIELD_CACHE.computeIfAbsent(
            entityClass.getName(), 
            k -> buildFieldMap(entityClass)
        );
        return fieldMap.get(fieldName);
    }
    
    /**
     * 构建字段映射
     */
    private Map<String, QueryColumn> buildFieldMap(Class<?> entityClass) {
        Map<String, QueryColumn> fieldMap = new ConcurrentHashMap<>();
        
        Field[] fields = getAllFields(entityClass);
        for (Field field : fields) {
            if (shouldSkipField(field)) {
                continue;
            }
            
            String javaFieldName = field.getName();
            String dbColumnName = camelToUnderscore(javaFieldName);
            fieldMap.put(javaFieldName, new QueryColumn(dbColumnName));
        }
        
        return fieldMap;
    }
    
    /**
     * 获取所有字段
     */
    private Field[] getAllFields(Class<?> clazz) {
        List<Field> allFields = new ArrayList<>();
        Class<?> currentClass = clazz;
        
        while (currentClass != null && currentClass != Object.class) {
            allFields.addAll(Arrays.asList(currentClass.getDeclaredFields()));
            currentClass = currentClass.getSuperclass();
        }
        
        return allFields.toArray(new Field[0]);
    }
    
    /**
     * 判断是否跳过字段
     */
    private boolean shouldSkipField(Field field) {
        int modifiers = field.getModifiers();
        if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) {
            return true;
        }
        
        String fieldName = field.getName();
        return fieldName.equals("serialVersionUID") || 
               fieldName.startsWith("$") ||
               fieldName.equals("class") ||
               fieldName.equals("pageNum") || 
               fieldName.equals("pageSize") || 
               fieldName.equals("orderBy") || 
               fieldName.equals("orderDirection");
    }
    
    /**
     * 驼峰转下划线
     */
    private String camelToUnderscore(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return camelCase;
        }
        
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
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
     * 判断值是否为空
     */
    private boolean isEmpty(Object value) {
        if (value == null) return true;
        if (value instanceof String str) return str.trim().isEmpty();
        if (value instanceof Collection<?> collection) return collection.isEmpty();
        return false;
    }
    
    /**
     * 解析日期
     */
    private LocalDateTime parseDate(String dateStr) {
        String[] patterns = {
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "yyyy/MM/dd",
            "yyyy-MM-dd'T'HH:mm:ss"
        };
        
        for (String pattern : patterns) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
                if (pattern.contains("HH:mm:ss")) {
                    return LocalDateTime.parse(dateStr, formatter);
                } else {
                    return LocalDate.parse(dateStr, formatter).atStartOfDay();
                }
            } catch (Exception ignored) {
            }
        }
        
        throw new IllegalArgumentException("无法解析日期格式: " + dateStr);
    }
}