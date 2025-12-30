package com.ruanzh.base;

import java.util.HashMap;
import java.util.Map;

import com.mybatisflex.core.query.QueryWrapper;

/**
 * BaseService更新链
 * 提供流式API进行更新操作
 * 
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public class BaseServiceUpdateChain<T> {
    
    private final BaseService<T> service;
    private final QueryWrapper queryWrapper;
    private final Map<String, Object> updateFields;

    public BaseServiceUpdateChain(BaseService<T> service) {
        this.service = service;
        this.queryWrapper = QueryWrapper.create();
        this.updateFields = new HashMap<>();
    }

    /**
     * 设置更新字段值
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> set(String column, Object value) {
        updateFields.put(column, value);
        return this;
    }

    /**
     * 等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> eq(String column, Object value) {
        queryWrapper.eq(column, value);
        return this;
    }

    /**
     * 不等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> ne(String column, Object value) {
        queryWrapper.ne(column, value);
        return this;
    }

    /**
     * IN条件
     * 
     * @param column 字段名
     * @param values 值数组
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> in(String column, Object... values) {
        queryWrapper.in(column, values);
        return this;
    }

    /**
     * 大于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> gt(String column, Object value) {
        queryWrapper.gt(column, value);
        return this;
    }

    /**
     * 大于等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> ge(String column, Object value) {
        queryWrapper.ge(column, value);
        return this;
    }

    /**
     * 小于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> lt(String column, Object value) {
        queryWrapper.lt(column, value);
        return this;
    }

    /**
     * 小于等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 更新链
     */
    public BaseServiceUpdateChain<T> le(String column, Object value) {
        queryWrapper.le(column, value);
        return this;
    }

    /**
     * 执行更新操作
     * 
     * @return 更新成功标识
     */
    public boolean update() {
        try {
            // 创建实体实例
            T updateEntity = service.getEntityClass().getDeclaredConstructor().newInstance();
            
            // 设置更新字段值
            for (Map.Entry<String, Object> entry : updateFields.entrySet()) {
                try {
                    java.lang.reflect.Field field = updateEntity.getClass().getDeclaredField(entry.getKey());
                    field.setAccessible(true);
                    field.set(updateEntity, entry.getValue());
                } catch (Exception e) {
                    // 忽略字段设置错误，可能是字段不存在
                }
            }
            
            // 执行更新
            return service.update(updateEntity, queryWrapper);
        } catch (Exception e) {
            throw new RuntimeException("更新操作失败", e);
        }
    }
}