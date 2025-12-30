package com.ruanzh.base;

import java.util.List;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;

/**
 * BaseService查询链
 * 提供流式API进行查询操作
 * 
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public class BaseServiceQueryChain<T> {
    
    private final BaseService<T> service;
    private final QueryWrapper queryWrapper;

    public BaseServiceQueryChain(BaseService<T> service) {
        this.service = service;
        this.queryWrapper = QueryWrapper.create();
    }

    /**
     * 等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> eq(String column, Object value) {
        queryWrapper.eq(column, value);
        return this;
    }

    /**
     * 不等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> ne(String column, Object value) {
        queryWrapper.ne(column, value);
        return this;
    }

    /**
     * 模糊查询条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> like(String column, Object value) {
        queryWrapper.like(column, value);
        return this;
    }

    /**
     * 大于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> gt(String column, Object value) {
        queryWrapper.gt(column, value);
        return this;
    }

    /**
     * 大于等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> ge(String column, Object value) {
        queryWrapper.ge(column, value);
        return this;
    }

    /**
     * 小于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> lt(String column, Object value) {
        queryWrapper.lt(column, value);
        return this;
    }

    /**
     * 小于等于条件
     * 
     * @param column 字段名
     * @param value 值
     * @return 查询链
     */
    public BaseServiceQueryChain<T> le(String column, Object value) {
        queryWrapper.le(column, value);
        return this;
    }

    /**
     * IN条件
     * 
     * @param column 字段名
     * @param values 值数组
     * @return 查询链
     */
    public BaseServiceQueryChain<T> in(String column, Object... values) {
        queryWrapper.in(column, values);
        return this;
    }

    /**
     * 排序（升序）
     * 
     * @param column 字段名
     * @return 查询链
     */
    public BaseServiceQueryChain<T> orderBy(String column) {
        queryWrapper.orderBy(column);
        return this;
    }

    /**
     * 排序（降序）
     * 
     * @param column 字段名
     * @return 查询链
     */
    public BaseServiceQueryChain<T> orderByDesc(String column) {
        queryWrapper.orderBy(column + " DESC");
        return this;
    }

    /**
     * 限制查询数量
     * 
     * @param limit 限制数量
     * @return 查询链
     */
    public BaseServiceQueryChain<T> limit(int limit) {
        queryWrapper.limit(limit);
        return this;
    }

    /**
     * 执行查询，返回列表
     * 
     * @return 实体列表
     */
    public List<T> list() {
        return service.list(queryWrapper);
    }

    /**
     * 执行查询，返回单个实体
     * 
     * @return 实体对象，如果不存在则返回null
     */
    public T one() {
        return service.getOne(queryWrapper);
    }

    /**
     * 执行统计查询
     * 
     * @return 数量
     */
    public long count() {
        return service.count(queryWrapper);
    }

    /**
     * 检查是否存在
     * 
     * @return 是否存在
     */
    public boolean exists() {
        return service.exists(queryWrapper);
    }

    /**
     * 执行分页查询
     * 
     * @param page 分页对象
     * @return 分页结果
     */
    public Page<T> page(Page<T> page) {
        return service.page(page, queryWrapper);
    }
}