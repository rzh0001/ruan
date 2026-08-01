package com.ruanzh.base;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.ErrorCode;
import com.ruanzh.util.QueryUtils;
import com.ruanzh.web.exception.BusinessException;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ResolvableType;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 通用Service实现基类
 * 扩展 MyBatis-Flex 的 ServiceImpl，实现 BaseService 接口
 * 子 Service 继承此类后无需再手动注入 Mapper 和实现 getMapper()/getEntityClass()
 *
 * @param <M> Mapper类型
 * @param <T> 实体类型
 * @author ruanzh
 * @since 1.0
 */
public abstract class BaseServiceImpl<M extends BaseMapper<T>, T> extends ServiceImpl<M, T> implements BaseService<T> {

    private static final Logger log = LoggerFactory.getLogger(BaseServiceImpl.class);

    private volatile Class<T> entityClass;

    @SuppressWarnings("unchecked")
    protected Class<T> getEntityClass() {
        if (entityClass == null) {
            ResolvableType resolvableType = ResolvableType.forClass(getClass()).as(BaseServiceImpl.class);
            entityClass = (Class<T>) resolvableType.getGeneric(1).resolve();
            if (entityClass == null) {
                throw new IllegalStateException("无法解析实体类类型，请确保 " + getClass().getName() + " 明确指定了泛型参数 T");
            }
        }
        return entityClass;
    }

    // ========== 覆盖 IService 默认方法以保持非selective行为（向后兼容） ==========

    /**
     * 插入实体（非selective模式，null字段也会插入）
     */
    @Override
    public boolean save(@NonNull T entity) {
        return getMapper().insert(entity) > 0;
    }

    /**
     * 批量插入
     */
    @Override
    public boolean saveBatch(@NonNull Collection<T> entities) {
        if (entities.isEmpty()) {
            return true;
        }
        return getMapper().insertBatch(entities) > 0;
    }

    /**
     * 保存或更新（非selective模式）
     */
    @Override
    public boolean saveOrUpdate(@NonNull T entity) {
        return getMapper().insertOrUpdate(entity, false) > 0;
    }

    /**
     * 根据主键更新（非selective模式，带警告日志）
     */
    @Override
    public boolean updateById(T entity) {
        int affected = getMapper().update(entity);
        if (affected == 0) {
            log.warn("updateById 未影响任何行，可能已被并发修改: entityClass={}", entity.getClass().getName());
        }
        return affected > 0;
    }

    // ========== 三步式业务方法 ==========

    @Override
    public T createEntity(T entity) {
        T checkedEntity = createCheck(entity);
        if (!save(checkedEntity)) {
            throw new RuntimeException("创建实体失败: " + entity.getClass().getSimpleName());
        }
        createSuccess(checkedEntity);
        clearCache();
        return checkedEntity;
    }

    @Override
    public T createCheck(T entity) {
        return entity;
    }

    @Override
    public void createSuccess(T entity) {
        // 默认空实现，子类可重写
    }

    @Override
    public T updateEntity(T entity) {
        T checkedEntity = updateCheck(entity);
        if (!updateById(checkedEntity)) {
            throw new RuntimeException("更新实体失败: " + entity.getClass().getSimpleName());
        }
        updateSuccess(checkedEntity);
        clearCache();
        return checkedEntity;
    }

    @Override
    public T updateCheck(T entity) {
        return entity;
    }

    @Override
    public void updateSuccess(T entity) {
        // 默认空实现，子类可重写
    }

    @Override
    public boolean deleteEntity(Serializable id) {
        T entity = deleteCheck(id);
        removeById(id);
        deleteSuccess(entity);
        clearCache();
        return true;
    }

    @Override
    public T deleteCheck(Serializable id) {
        // 默认存在性检查，子类可按需重写添加业务校验
        T entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, getEntityClass().getSimpleName() + "不存在，无法删除，ID: " + id);
        }
        return entity;
    }

    @Override
    public void deleteSuccess(T entity) {
        // 默认空实现，子类可重写
    }

    @Override
    public boolean batchDeleteEntity(List<? extends Serializable> ids) {
        List<T> entities = batchDeleteCheck(ids);
        removeByIds(ids);
        batchDeleteSuccess(entities);
        clearCache();
        return true;
    }

    @Override
    public List<T> batchDeleteCheck(List<? extends Serializable> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("删除ID列表不能为空");
        }
        List<T> entities = listByIds(ids);
        if (entities.size() != ids.size()) {
            throw new RuntimeException("部分实体不存在，无法批量删除");
        }
        return entities;
    }

    @Override
    public void batchDeleteSuccess(List<T> entities) {
        // 默认空实现，子类可重写
    }

    // ========== 通用查询方法 ==========

    @Override
    public Page<T> pageWithQuery(Page<T> page, Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        return page(page, queryWrapper);
    }

    @Override
    public List<T> listWithQuery(Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        return list(queryWrapper);
    }

    @Override
    public long countWithQuery(Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        return count(queryWrapper);
    }

    @Override
    public T getEntityById(Serializable id) {
        T entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("实体不存在，ID: " + id);
        }
        return entity;
    }

    @Override
    public boolean batchDelete(List<? extends Serializable> ids) {
        return removeByIds(ids);
    }

    @Override
    public boolean existsById(Serializable id) {
        return getById(id) != null;
    }

    @Override
    public T getFirst(QueryWrapper queryWrapper) {
        return getMapper().selectOneByQuery(queryWrapper);
    }

    // ========== 导入导出方法 ==========

    @Override
    public List<T> exportData(Object queryDto) {
        return listWithQuery(queryDto);
    }

    @Override
    public int importData(List<T> dataList) {
        saveBatch(dataList);
        return dataList.size();
    }

    // ========== 缓存相关方法 ==========

    @Override
    public void clearCache() {
        // 默认空实现，子类可重写
    }

    @Override
    public void refreshCache() {
        clearCache();
    }
}
