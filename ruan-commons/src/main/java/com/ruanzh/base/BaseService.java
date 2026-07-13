package com.ruanzh.base;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;

import java.io.Serializable;
import java.util.List;

/**
 * 通用Service基类接口
 * 继承 MyBatis-Flex 的 IService，统一项目中所有 Service 接口的契约
 *
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public interface BaseService<T> extends IService<T> {

    // ========== 三步式业务方法 ==========

    /**
     * 创建实体（三步式）
     *
     * @param entity 实体对象
     * @return 创建的实体（包含主键）
     */
    T createEntity(T entity);

    /**
     * 创建前检查
     */
    T createCheck(T entity);

    /**
     * 创建成功后处理
     */
    void createSuccess(T entity);

    /**
     * 更新实体（三步式）
     *
     * @param entity 实体对象
     * @return 更新后的实体
     */
    T updateEntity(T entity);

    /**
     * 更新前检查
     */
    T updateCheck(T entity);

    /**
     * 更新成功后处理
     */
    void updateSuccess(T entity);

    /**
     * 删除实体（三步式）
     *
     * @param id 实体ID
     * @return 删除成功标识
     */
    boolean deleteEntity(Serializable id);

    /**
     * 删除前检查
     */
    T deleteCheck(Serializable id);

    /**
     * 删除成功后处理
     */
    void deleteSuccess(T entity);

    /**
     * 批量删除实体（三步式）
     *
     * @param ids ID列表
     * @return 删除成功标识
     */
    boolean batchDeleteEntity(List<? extends Serializable> ids);

    /**
     * 批量删除前检查
     */
    List<T> batchDeleteCheck(List<? extends Serializable> ids);

    /**
     * 批量删除成功后处理
     */
    void batchDeleteSuccess(List<T> entities);

    // ========== 通用查询方法 ==========

    /**
     * 通用分页查询
     */
    Page<T> pageWithQuery(Page<T> page, Object queryDto);

    /**
     * 通用列表查询
     */
    List<T> listWithQuery(Object queryDto);

    /**
     * 通用统计查询
     */
    long countWithQuery(Object queryDto);

    /**
     * 根据ID获取实体，不存在则抛出异常
     */
    T getEntityById(Serializable id);

    /**
     * 批量删除（简化版）
     */
    boolean batchDelete(List<? extends Serializable> ids);

    /**
     * 根据ID检查实体是否存在
     */
    boolean existsById(Serializable id);

    /**
     * 根据查询条件获取第一个实体
     */
    T getFirst(QueryWrapper queryWrapper);

    // ========== 导入导出方法 ==========

    /**
     * 导出数据
     */
    List<T> exportData(Object queryDto);

    /**
     * 导入数据
     *
     * @return 导入成功的数量
     */
    int importData(List<T> dataList);

    // ========== 缓存相关方法 ==========

    /**
     * 清除缓存
     */
    void clearCache();

    /**
     * 刷新缓存
     */
    void refreshCache();
}
