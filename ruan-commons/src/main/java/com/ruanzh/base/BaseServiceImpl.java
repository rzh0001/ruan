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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.ResolvableType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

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

    /** 分页每页上限：客户端传入超过该值的 pageSize 一律收敛到该值，防止单页无上限。 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 未指定页大小时的兜底每页条数。 */
    public static final int DEFAULT_PAGE_SIZE = 10;

    /** 不分页 /list 查询的默认最大返回行数（原无 LIMIT，可一次拖出整表）。 */
    public static final int MAX_LIST_SIZE = 100;

    /** 导出接口的最大导出行数上限，避免导出拖垮数据库/内存。 */
    public static final int MAX_EXPORT_SIZE = 10000;

    private volatile Class<T> entityClass;

    /**
     * 删除事务模板（惰性解析，子类无需依赖 Spring 构造注入）：
     * {@code deleteEntity}/{@code batchDeleteEntity} 把「主表逻辑删除 + 子类 deleteSuccess 清理关联行」
     * 放进同一事务，关联清理抛错时主表删除一并回滚，避免主表已删而关联行残留。
     *
     * <p>{@code ObjectProvider} 缺省为空（纯单元测试 new 出来的 Service 没有 Spring 容器）：
     * 此时退化为无事务顺序执行，保持原有调用语义。Spring 容器中由 Spring 注入
     * {@code PlatformTransactionManager} 的 provider，首次删除时解析并缓存 {@link TransactionTemplate}。</p>
     */
    private ObjectProvider<PlatformTransactionManager> transactionManagerProvider;

    /** 惰性构造的事务模板（双重检查：volatile + 局部变量）。 */
    private volatile TransactionTemplate transactionTemplate;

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
        return inTransaction(() -> {
            T entity = deleteCheck(id);
            removeById(id);
            deleteSuccess(entity);
            clearCache();
            return true;
        });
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
        return inTransaction(() -> {
            List<T> entities = batchDeleteCheck(ids);
            removeByIds(ids);
            batchDeleteSuccess(entities);
            clearCache();
            return true;
        });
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

    /**
     * 在事务中执行删除动作（主表逻辑删除 + 子类 deleteSuccess 关联清理）。
     *
     * <p>事务边界放在基类：删除主表与其关联行必须在同一事务，子类无需各自加
     * {@code @Transactional}（避免漏加、自调用失效或子类覆盖 deleteEntity 绕过清理）。
     * 无 Spring 容器（单元测试直接 new）或容器未提供 PlatformTransactionManager 时
     * 退化为直接执行（与原行为一致，保证既有测试语义）。</p>
     */
    private boolean inTransaction(java.util.function.Supplier<Boolean> action) {
        TransactionTemplate template = resolveTransactionTemplate();
        if (template == null) {
            return Boolean.TRUE.equals(action.get());
        }
        return Boolean.TRUE.equals(template.execute(status -> action.get()));
    }

    /**
     * 解析删除事务模板。Spring 容器存在时由 Spring 注入
     * {@code ObjectProvider<PlatformTransactionManager>}；取不到（纯单测）返回 null。
     */
    private TransactionTemplate resolveTransactionTemplate() {
        TransactionTemplate template = transactionTemplate;
        if (template != null) {
            return template;
        }
        ObjectProvider<PlatformTransactionManager> provider = transactionManagerProvider;
        if (provider == null) {
            return null;
        }
        synchronized (this) {
            if (transactionTemplate == null) {
                PlatformTransactionManager manager = provider.getIfAvailable();
                if (manager == null) {
                    return null;
                }
                // 显式设置默认传播行为 REQUIRED：语义即「无事务则新开，有事务则加入」
                TransactionTemplate created = new TransactionTemplate(manager);
                created.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRED);
                transactionTemplate = created;
            }
            return transactionTemplate;
        }
    }

    /**
     * Spring 容器注入事务管理器提供者（setter 注入在父类上同样生效；纯单测不注入时事务退化为无事务执行）。
     */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setTransactionManagerProvider(ObjectProvider<PlatformTransactionManager> provider) {
        this.transactionManagerProvider = provider;
        this.transactionTemplate = null;
    }

    // ========== 通用查询方法 ==========

    /**
     * 通用分页查询。
     *
     * <p>统一在服务层收敛分页参数：record 查询 DTO 不继承 {@code BaseQueryDto}，
     * 其 {@code @Max(100)} 等校验注解不会生效，controller 的 {@code new Page<>(pageNum, pageSize)}
     * 直接透传用户输入。这里把 pageNumber 归一到 ≥1、pageSize 归一到 [1, {@link #MAX_PAGE_SIZE}]，
     * 保证任何 DTO/入口都无法请求超大单页。</p>
     */
    @Override
    public Page<T> pageWithQuery(Page<T> page, Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        return page(clampPage(page), queryWrapper);
    }

    /**
     * 不分页列表查询。默认加 LIMIT 上限（{@link #MAX_LIST_SIZE}），避免 /list 无 LIMIT 拖全表。
     */
    @Override
    public List<T> listWithQuery(Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        queryWrapper.limit(MAX_LIST_SIZE);
        return list(queryWrapper);
    }

    @Override
    public long countWithQuery(Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        return count(queryWrapper);
    }

    /**
     * 收敛分页参数：页码至少 1，页大小至少 1 且不超过 {@link #MAX_PAGE_SIZE}；null 页返回默认页。
     */
    protected static <T> Page<T> clampPage(Page<T> page) {
        if (page == null) {
            return new Page<>(1, DEFAULT_PAGE_SIZE);
        }
        if (page.getPageNumber() < 1) {
            page.setPageNumber(1);
        }
        long size = page.getPageSize();
        if (size < 1) {
            page.setPageSize(DEFAULT_PAGE_SIZE);
        } else if (size > MAX_PAGE_SIZE) {
            page.setPageSize(MAX_PAGE_SIZE);
        }
        return page;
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

    /**
     * 导出数据：与 /list 不同，导出允许更大结果集，但仍有 {@link #MAX_EXPORT_SIZE} 行硬上限，
     * 避免一次导出拖出整表。
     */
    @Override
    public List<T> exportData(Object queryDto) {
        Class<T> entityClass = getEntityClass();
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, entityClass);
        QueryUtils.addDefaultOrder(queryWrapper, entityClass);
        queryWrapper.limit(MAX_EXPORT_SIZE);
        return list(queryWrapper);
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
}
