package com.ruanzh.base;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.util.QueryUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 通用Service基类
 * 直接使用BaseMapper，不继承IService
 * 
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public interface BaseService<T> {

    Logger log = LoggerFactory.getLogger(BaseService.class);

    /**
     * 获取Mapper实例
     * 子类需要实现此方法
     * 
     * @return Mapper实例
     */
    BaseMapper<T> getMapper();

    /**
     * 获取实体类Class
     * 子类需要实现此方法
     * 
     * @return 实体类Class
     */
    Class<T> getEntityClass();

    // ========== 基础CRUD操作 ==========

    /**
     * 插入实体并返回实体（包含生成的主键）
     * 
     * @param entity 实体对象
     * @return 插入后的实体（包含主键）
     */
    default T save(T entity) {
        getMapper().insert(entity);
        return entity;
    }

    /**
     * 批量插入
     * 
     * @param entities 实体列表
     * @return 插入成功的数量
     */
    default int saveBatch(Collection<T> entities) {
        return getMapper().insertBatch(entities);
    }

    /**
     * 根据ID删除
     * 
     * @param id 主键ID
     * @return 删除成功标识
     */
    default boolean removeById(Serializable id) {
        return getMapper().deleteById(id) > 0;
    }

    /**
     * 根据条件删除
     * 
     * @param queryWrapper 查询条件
     * @return 删除成功标识
     */
    default boolean remove(QueryWrapper queryWrapper) {
        return getMapper().deleteByQuery(queryWrapper) > 0;
    }

    /**
     * 批量更新
     * 
     * @param entities 实体列表
     * @return 更新成功标识
     */
    default boolean updateBatch(Collection<T> entities) {
        if (entities == null || entities.isEmpty()) {
            return true;
        }
        int successCount = 0;
        for (T entity : entities) {
            if (getMapper().update(entity) > 0) {
                successCount++;
            }
        }
        if (successCount != entities.size()) {
            log.warn("updateBatch 部分更新失败: {}/{}", successCount, entities.size());
        }
        return successCount == entities.size();
    }

    /**
     * 根据条件更新实体
     * 
     * @param entity 实体对象
     * @param queryWrapper 查询条件
     * @return 更新成功标识
     */
    default boolean update(T entity, QueryWrapper queryWrapper) {
        return getMapper().updateByQuery(entity, queryWrapper) > 0;
    }

    /**
     * 根据条件查询第一个实体
     * 
     * @param queryWrapper 查询条件
     * @return 实体对象，如果不存在则返回null
     */
    default T getFirst(QueryWrapper queryWrapper) {
        queryWrapper.limit(1);
        List<T> list = list(queryWrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 根据条件查询最后一个实体
     * 
     * @param queryWrapper 查询条件
     * @return 实体对象，如果不存在则返回null
     */
    default T getLast(QueryWrapper queryWrapper) {
        queryWrapper.orderBy("id DESC").limit(1);
        List<T> list = list(queryWrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 保存或更新实体
     * 如果实体ID为空则插入，否则更新
     * 
     * @param entity 实体对象
     * @return 保存或更新后的实体
     */
    default T saveOrUpdate(T entity) {
        try {
            // 通过反射获取ID字段
            java.lang.reflect.Field idField = entity.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            Object id = idField.get(entity);
            
            if (id == null) {
                return save(entity);
            } else {
                return updateById(entity);
            }
        } catch (Exception e) {
            log.warn("反射获取ID字段失败，默认执行插入: entityClass={}", entity.getClass().getName(), e);
            return save(entity);
        }
    }

    /**
     * 批量保存或更新
     * 
     * @param entities 实体列表
     * @return 操作成功的数量
     */
    default int saveOrUpdateBatch(Collection<T> entities) {
        int count = 0;
        for (T entity : entities) {
            saveOrUpdate(entity);
            count++;
        }
        return count;
    }

    /**
     * 根据ID列表批量删除
     * 
     * @param ids ID列表
     * @return 删除成功标识
     */
    default boolean removeByIds(Collection<? extends Serializable> ids) {
        return getMapper().deleteBatchByIds(ids) > 0;
    }

    /**
     * 更新实体并返回实体
     * 
     * @param entity 实体对象
     * @return 更新后的实体
     */
    default T updateById(T entity) {
        getMapper().update(entity);
        return entity;
    }

    /**
     * 根据ID查询
     * 
     * @param id 主键ID
     * @return 实体对象
     */
    default T getById(Serializable id) {
        return getMapper().selectOneById(id);
    }

    /**
     * 根据ID列表查询
     * 
     * @param ids ID列表
     * @return 实体列表
     */
    default List<T> listByIds(Collection<? extends Serializable> ids) {
        return getMapper().selectListByIds(ids);
    }

    /**
     * 根据条件查询列表
     * 
     * @param queryWrapper 查询条件
     * @return 实体列表
     */
    default List<T> list(QueryWrapper queryWrapper) {
        return getMapper().selectListByQuery(queryWrapper);
    }

    /**
     * 查询所有
     * 
     * @return 实体列表
     */
    default List<T> list() {
        return getMapper().selectAll();
    }

    /**
     * 根据条件统计数量
     * 
     * @param queryWrapper 查询条件
     * @return 数量
     */
    default long count(QueryWrapper queryWrapper) {
        return getMapper().selectCountByQuery(queryWrapper);
    }

    /**
     * 统计总数
     * 
     * @return 总数
     */
    default long count() {
        return getMapper().selectCountByQuery(QueryWrapper.create());
    }

    /**
     * 分页查询
     * 
     * @param page 分页对象
     * @param queryWrapper 查询条件
     * @return 分页结果
     */
    default Page<T> page(Page<T> page, QueryWrapper queryWrapper) {
        return getMapper().paginate(page, queryWrapper);
    }

    // ========== 业务方法 ==========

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
     * 根据条件查询列表
     * 
     * @param queryDto 查询DTO
     * @return 实体列表
     */
    default List<T> listWithQuery(Object queryDto) {
        // 获取实体类型
        Class<T> entityClass = getEntityClass();
        
        // 构建查询条件
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        
        // 添加默认排序
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        
        // 执行查询
        return list(queryWrapper);
    }

    /**
     * 统计查询结果数量
     * 
     * @param queryDto 查询DTO
     * @return 数量
     */
    default long countWithQuery(Object queryDto) {
        // 获取实体类型
        Class<T> entityClass = getEntityClass();
        
        // 构建查询条件
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        
        // 执行统计查询
        return count(queryWrapper);
    }

    /**
     * 检查实体是否存在
     * 
     * @param id 实体ID
     * @return 是否存在
     */
    default boolean existsById(Serializable id) {
        return getById(id) != null;
    }

    /**
     * 根据条件检查实体是否存在
     * 
     * @param queryWrapper 查询条件
     * @return 是否存在
     */
    default boolean exists(QueryWrapper queryWrapper) {
        return count(queryWrapper) > 0;
    }

    /**
     * 根据条件查询单个实体
     * 
     * @param queryWrapper 查询条件
     * @return 实体对象，如果不存在则返回null
     */
    default T getOne(QueryWrapper queryWrapper) {
        return getMapper().selectOneByQuery(queryWrapper);
    }

    /**
     * 获取实体详情（带异常处理）
     * 
     * @param id 实体ID
     * @return 实体详情
     * @throws RuntimeException 实体不存在时抛出异常
     */
    default T getEntityById(Serializable id) {
        T entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("实体不存在，ID: " + id);
        }
        return entity;
    }

    /**
     * 批量删除实体
     * 
     * @param ids ID列表
     * @return 删除成功标识
     */
    default boolean batchDelete(List<? extends Serializable> ids) {
        return removeByIds(ids);
    }

    // ========== 三步式业务方法 ==========

    /**
     * 创建实体（三步式）
     * 1. createCheck() - 创建前检查，一般只需要重写这个方法即可
     * 2. save() - 插入实体并返回（包含主键）
     * 3. createSuccess() - 创建后处理，主要用于事件通知等事务
     * 
     * @param entity 实体对象
     * @return 创建的实体（包含主键）
     */
    default T createEntity(T entity) {
        T checkedEntity = createCheck(entity);
        T savedEntity = save(checkedEntity);
        createSuccess(savedEntity);
        return savedEntity;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    default T createCheck(T entity) {
        // 默认直接返回实体，子类可以重写
        return entity;
    }

    /**
     * 创建成功后处理
     * 子类可以重写此方法实现创建后的业务处理
     * 
     * @param entity 已创建的实体（包含主键）
     */
    default void createSuccess(T entity) {
        // 默认空实现，子类可以重写
    }

    /**
     * 更新实体（三步式）
     * 1. updateCheck() - 更新前检查，返回处理后的实体
     * 2. updateById() - 更新实体并返回
     * 3. updateSuccess() - 更新后处理
     * 
     * @param entity 实体对象
     * @return 更新后的实体
     */
    default T updateEntity(T entity) {
        // 第一步：更新前检查，返回处理后的实体
        T checkedEntity = updateCheck(entity);
        
        // 第二步：更新实体并返回
        T updatedEntity = updateById(checkedEntity);
        
        // 第三步：更新后处理
        updateSuccess(updatedEntity);
        
        return updatedEntity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    default T updateCheck(T entity) {
        // 默认直接返回实体，子类可以重写
        return entity;
    }

    /**
     * 更新成功后处理
     * 子类可以重写此方法实现更新后的业务处理
     * 
     * @param entity 已更新的实体
     */
    default void updateSuccess(T entity) {
        // 默认空实现，子类可以重写
    }

    /**
     * 删除实体（三步式）
     * 1. deleteCheck() - 删除前检查，验证是否可以删除
     * 2. removeById() - 执行删除操作
     * 3. deleteSuccess() - 删除后处理，清理关联数据等
     * 
     * @param id 实体ID
     * @return 删除成功标识
     */
    default boolean deleteEntity(Serializable id) {
        // 第一步：删除前检查，获取要删除的实体并验证
        T entity = deleteCheck(id);
        
        // 第二步：执行删除操作
        boolean success = removeById(id);
        
        // 第三步：删除后处理（只有删除成功才执行）
        if (success) {
            deleteSuccess(entity);
        }
        
        return success;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    default T deleteCheck(Serializable id) {
        // 检查实体是否存在
        T entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("实体不存在，无法删除，ID: " + id);
        }
        
        // 默认允许删除，子类可以重写添加业务检查
        return entity;
    }

    /**
     * 删除成功后处理
     * 子类可以重写此方法实现删除后的业务处理
     * 
     * @param entity 已删除的实体
     */
    default void deleteSuccess(T entity) {
        // 默认空实现，子类可以重写
    }

    /**
     * 批量删除实体（三步式）
     * 1. batchDeleteCheck() - 批量删除前检查
     * 2. removeByIds() - 执行批量删除
     * 3. batchDeleteSuccess() - 批量删除后处理
     * 
     * @param ids ID列表
     * @return 删除成功标识
     */
    default boolean batchDeleteEntity(List<? extends Serializable> ids) {
        // 第一步：批量删除前检查，获取要删除的实体列表
        List<T> entities = batchDeleteCheck(ids);
        
        // 第二步：执行批量删除
        boolean success = removeByIds(ids);
        
        // 第三步：批量删除后处理（只有删除成功才执行）
        if (success) {
            batchDeleteSuccess(entities);
        }
        
        return success;
    }

    /**
     * 批量删除前检查
     * 子类可以重写此方法实现批量删除前的业务检查
     * 
     * @param ids ID列表
     * @return 要删除的实体列表（用于删除后处理）
     * @throws RuntimeException 当有实体不存在或不允许删除时抛出异常
     */
    default List<T> batchDeleteCheck(List<? extends Serializable> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("删除ID列表不能为空");
        }
        
        // 检查所有实体是否存在
        List<T> entities = listByIds(ids);
        if (entities.size() != ids.size()) {
            throw new RuntimeException("部分实体不存在，无法批量删除");
        }
        
        // 默认允许删除，子类可以重写添加业务检查
        return entities;
    }

    /**
     * 批量删除成功后处理
     * 子类可以重写此方法实现批量删除后的业务处理
     * 
     * @param entities 已删除的实体列表
     */
    default void batchDeleteSuccess(List<T> entities) {
        // 默认空实现，子类可以重写
    }

    // ========== 链式操作方法 ==========

    /**
     * 创建查询链
     * 
     * @return 查询链对象
     */
    default BaseServiceQueryChain<T> queryChain() {
        return new BaseServiceQueryChain<>(this);
    }

    /**
     * 创建更新链
     * 
     * @return 更新链对象
     */
    default BaseServiceUpdateChain<T> updateChain() {
        return new BaseServiceUpdateChain<>(this);
    }

    // ========== 导入导出方法 ==========

    /**
     * 导出数据（基础实现）
     * 子类可以重写此方法实现具体的导出逻辑
     * 
     * @param queryDto 查询条件
     * @return 导出的数据列表
     */
    default List<T> exportData(Object queryDto) {
        return listWithQuery(queryDto);
    }

    /**
     * 导入数据（基础实现）
     * 子类可以重写此方法实现具体的导入逻辑
     * 
     * @param dataList 要导入的数据列表
     * @return 导入成功的数量
     */
    default int importData(List<T> dataList) {
        return saveBatch(dataList);
    }

    // ========== 状态管理方法 ==========

    /**
     * 启用实体（设置状态为1）
     * 适用于有status字段的实体
     * 
     * @param id 实体ID
     * @return 更新成功标识
     */
    default boolean enable(Serializable id) {
        return updateChain()
                .set("status", 1)
                .eq("id", id)
                .update();
    }

    /**
     * 禁用实体（设置状态为0）
     * 适用于有status字段的实体
     * 
     * @param id 实体ID
     * @return 更新成功标识
     */
    default boolean disable(Serializable id) {
        return updateChain()
                .set("status", 0)
                .eq("id", id)
                .update();
    }

    /**
     * 批量启用实体
     * 
     * @param ids ID列表
     * @return 更新成功标识
     */
    default boolean batchEnable(List<? extends Serializable> ids) {
        return updateChain()
                .set("status", 1)
                .in("id", ids.toArray())
                .update();
    }

    /**
     * 批量禁用实体
     * 
     * @param ids ID列表
     * @return 更新成功标识
     */
    default boolean batchDisable(List<? extends Serializable> ids) {
        return updateChain()
                .set("status", 0)
                .in("id", ids.toArray())
                .update();
    }

    /**
     * 切换实体状态
     * 
     * @param id 实体ID
     * @return 更新成功标识
     */
    default boolean toggleStatus(Serializable id) {
        T entity = getById(id);
        if (entity == null) {
            return false;
        }
        
        try {
            java.lang.reflect.Field statusField = entity.getClass().getDeclaredField("status");
            statusField.setAccessible(true);
            Integer currentStatus = (Integer) statusField.get(entity);
            Integer newStatus = (currentStatus == 1) ? 0 : 1;
            
            return updateChain()
                    .set("status", newStatus)
                    .eq("id", id)
                    .update();
        } catch (Exception e) {
            log.warn("toggleStatus 反射操作失败: id={}, entityClass={}", id, entity.getClass().getName(), e);
            return false;
        }
    }

    // ========== 排序管理方法 ==========

    /**
     * 更新排序
     * 适用于有sortOrder字段的实体
     * 
     * @param id 实体ID
     * @param sortOrder 新的排序值
     * @return 更新成功标识
     */
    default boolean updateSort(Serializable id, Integer sortOrder) {
        return updateChain()
                .set("sortOrder", sortOrder)
                .eq("id", id)
                .update();
    }

    /**
     * 获取下一个排序值
     * 
     * @return 下一个排序值
     */
    default Integer getNextSortOrder() {
        T lastEntity = queryChain()
                .orderByDesc("sortOrder")
                .limit(1)
                .one();
        
        if (lastEntity == null) {
            return 1;
        }
        
        try {
            java.lang.reflect.Field sortField = lastEntity.getClass().getDeclaredField("sortOrder");
            sortField.setAccessible(true);
            Integer maxSort = (Integer) sortField.get(lastEntity);
            return (maxSort == null ? 0 : maxSort) + 1;
        } catch (Exception e) {
            log.warn("getNextSortOrder 反射操作失败", e);
            return 1;
        }
    }
    
    // ========== 缓存相关方法 ==========

    /**
     * 清除缓存
     * 子类可以重写此方法实现具体的缓存清除逻辑
     */
    default void clearCache() {
        // 默认空实现，子类可以重写
    }

    /**
     * 刷新缓存
     * 子类可以重写此方法实现具体的缓存刷新逻辑
     */
    default void refreshCache() {
        clearCache();
        // 子类可以重写添加缓存预热逻辑
    }
}