package com.ruanzh.util;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.mybatisflex.core.query.QueryMethods.column;

/**
 * 通用查询工具类
 * 用于动态构建MyBatis-Flex查询条件
 * 
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class QueryUtils {

    /**
     * 根据查询DTO动态构建QueryWrapper
     * 
     * @param queryDto 查询DTO对象
     * @param entityClass 实体类Class
     * @param <T> 实体类型
     * @return QueryWrapper查询条件
     */
    public static <T> QueryWrapper buildQueryWrapper(Object queryDto, Class<T> entityClass) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        if (queryDto == null) {
            return queryWrapper;
        }
        
        try {
            // 获取查询DTO的所有字段（遍历类层级，支持继承的父类字段）
            Field[] fields = getAllFields(queryDto.getClass());
            
            for (Field field : fields) {
                // 跳过分页参数
                if (isPaginationField(field.getName())) {
                    continue;
                }
                
                // 获取字段值
                Object value = getFieldValue(queryDto, field);
                if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
                    continue;
                }
                
                // 构建查询条件
                addQueryCondition(queryWrapper, field.getName(), value);
            }
            
        } catch (Exception e) {
            log.error("构建查询条件失败", e);
        }
        
        return queryWrapper;
    }

    /**
     * 判断是否为分页字段
     */
    private static boolean isPaginationField(String fieldName) {
        List<String> paginationFields = Arrays.asList("pageNum", "pageSize", "current", "size");
        return paginationFields.contains(fieldName);
    }

    /**
     * 获取类及其所有父类的字段（排除 Object）
     */
    private static Field[] getAllFields(Class<?> clazz) {
        List<Field> allFields = new ArrayList<>();
        Class<?> currentClass = clazz;
        while (currentClass != null && currentClass != Object.class) {
            allFields.addAll(Arrays.asList(currentClass.getDeclaredFields()));
            currentClass = currentClass.getSuperclass();
        }
        return allFields.toArray(new Field[0]);
    }

    /**
     * 获取字段值
     */
    private static Object getFieldValue(Object obj, Field field) {
        try {
            // 对于Record类型，使用getter方法
            if (obj.getClass().isRecord()) {
                Method method = obj.getClass().getMethod(field.getName());
                return method.invoke(obj);
            } else {
                // 对于普通类，使用字段访问
                field.setAccessible(true);
                return field.get(obj);
            }
        } catch (Exception e) {
            log.warn("获取字段值失败: {}", field.getName(), e);
            return null;
        }
    }

    /**
     * 添加查询条件 - 使用QueryColumn实现类型安全的动态查询
     */
    private static void addQueryCondition(QueryWrapper queryWrapper, String fieldName, Object value) {
        try {
            // 将驼峰命名转换为下划线命名
            String columnName = StringUtil.camelToUnderline(fieldName);
            
            // 创建QueryColumn
            QueryColumn column = column(columnName);
            
            // 根据字段名和值类型决定查询方式
            if (value instanceof String) {
                String strValue = (String) value;
                if (isLikeField(fieldName)) {
                    // 模糊查询 - 使用QueryColumn的like方法
                    queryWrapper.and(column.like("%" + strValue + "%"));
                } else {
                    // 精确查询 - 使用QueryColumn的eq方法
                    queryWrapper.and(column.eq(strValue));
                }
            } else if (value instanceof List) {
                // 列表类型使用IN查询
                List<?> listValue = (List<?>) value;
                if (!listValue.isEmpty()) {
                    queryWrapper.and(column.in(listValue));
                }
            } else {
                // 数值类型精确查询 - 使用QueryColumn的eq方法
                queryWrapper.and(column.eq(value));
            }
            
        } catch (Exception e) {
            log.warn("添加查询条件失败: {} = {}", fieldName, value, e);
        }
    }

    /**
     * 判断是否为模糊查询字段
     * 通常名称、描述等字段使用模糊查询
     */
    private static boolean isLikeField(String fieldName) {
        List<String> likeFields = Arrays.asList(
            "name", "loginName", "nickname", "realName", "title", 
            "description", "remark", "comment", "content", "email"
        );
        
        return likeFields.stream().anyMatch(fieldName::contains);
    }

    /**
     * 为QueryWrapper添加默认排序 - 使用QueryColumn实现类型安全的排序
     * 
     * @param queryWrapper 查询条件
     * @param entityClass 实体类
     * @param <T> 实体类型
     */
    public static <T> void addDefaultOrder(QueryWrapper queryWrapper, Class<T> entityClass) {
        try {
            // 使用QueryColumn创建排序字段
            QueryColumn updatedColumn = column("updated");            
            // 添加默认排序（优先按创建时间倒序，其次按ID倒序）
            // 这样可以确保新创建的记录排在前面，同时保证排序的一致性
            queryWrapper.orderBy(updatedColumn.desc());
            
        } catch (Exception e) {
            log.warn("添加默认排序失败", e);
        }
    }
}