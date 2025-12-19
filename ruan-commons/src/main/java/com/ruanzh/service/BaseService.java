package com.ruanzh.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.ruanzh.util.QueryUtils;

/**
 * 通用Service基类
 * 提供通用的分页查询方法
 * 
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public interface BaseService<T> extends IService<T> {

    /**
     * 通用分页查询方法
     * 根据查询DTO自动构建查询条件
     * 
     * @param page 分页对象
     * @param queryDto 查询DTO
     * @return 分页结果
     */
    default Page<T> pageWithQuery(Page<T> page, Object queryDto) {
        // 获取实体类型
        Class<T> entityClass = getEntityClass();
        
        // 构建查询条件
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        
        // 添加默认排序
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        
        // 执行分页查询
        return page(page, queryWrapper);
    }

    /**
     * 获取实体类Class
     * 子类需要实现此方法
     * 
     * @return 实体类Class
     */
    Class<T> getEntityClass();
}