package com.ruanzh.base;

import com.mybatisflex.core.BaseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 第二阶段 2.3：删除主表 + 子类 deleteSuccess 清理关联行必须在同一事务。
 *
 * <p>验证 {@link BaseServiceImpl#deleteEntity}/{@link BaseServiceImpl#batchDeleteEntity} 的事务边界：
 * 子类 {@code deleteSuccess} 清理关联行抛错时，主表删除的 {@code removeById} 结果不被提交——
 * 事务管理器收到 rollback（doRollback）而不是 doCommit；正常路径则提交。
 * 用真实 {@link AbstractPlatformTransactionManager} 子类记录 begin/commit/rollback 事件，
 * 不连库、不启动 Spring 容器。</p>
 */
@ExtendWith(MockitoExtension.class)
class BaseServiceImplDeleteTransactionTest {

    @Mock
    private BaseMapper<FakeEntity> mapper;

    /** 模拟子类钩子抛错的 Service。 */
    static class FailingHookService extends BaseServiceImpl<BaseMapper<FakeEntity>, FakeEntity> {
        boolean throwOnDeleteSuccess = true;

        @Override
        public void deleteSuccess(FakeEntity entity) {
            if (throwOnDeleteSuccess) {
                throw new IllegalStateException("关联清理失败（模拟）");
            }
        }
    }

    static class FakeEntity {
        private UUID id;

        FakeEntity(UUID id) {
            this.id = id;
        }

        public UUID getId() {
            return id;
        }
    }

    /** 记录 doBegin/doCommit/doRollback 调用的内存事务管理器（无真实数据源）。 */
    static class RecordingTransactionManager extends AbstractPlatformTransactionManager {
        final List<String> events = new ArrayList<>();

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            events.add("begin");
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            events.add("commit");
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            events.add("rollback");
        }
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<org.springframework.transaction.PlatformTransactionManager> providerOf(
            org.springframework.transaction.PlatformTransactionManager manager) {
        ObjectProvider<org.springframework.transaction.PlatformTransactionManager> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(manager);
        return provider;
    }

    private FailingHookService serviceWith(FakeEntity entity, ObjectProvider<?> provider, boolean failHook) {
        FailingHookService service = new FailingHookService();
        service.throwOnDeleteSuccess = failHook;
        ReflectionTestUtils.setField(service, "mapper", mapper);
        ReflectionTestUtils.setField(service, "transactionManagerProvider", provider);
        when(mapper.selectOneById(entity.getId())).thenReturn(entity);
        when(mapper.deleteById(entity.getId())).thenReturn(1);
        return service;
    }

    @Test
    void deleteEntity_rollsBackMainTableDeleteWhenRelationCleanupThrows() {
        UUID id = UUID.randomUUID();
        FakeEntity entity = new FakeEntity(id);
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        FailingHookService service = serviceWith(entity, providerOf(txManager), true);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.deleteEntity(id));
        assertTrue(ex.getMessage().contains("关联清理失败"));

        // 主表删除执行过（在事务内），但事务回滚；
        assertTrue(txManager.events.contains("begin"), "应开启事务: " + txManager.events);
        assertTrue(txManager.events.contains("rollback"), "关联清理失败必须回滚: " + txManager.events);
        assertEquals(false, txManager.events.contains("commit"), "失败路径不得提交: " + txManager.events);
    }

    @Test
    void deleteEntity_commitsWhenRelationCleanupSucceeds() {
        UUID id = UUID.randomUUID();
        FakeEntity entity = new FakeEntity(id);
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        FailingHookService service = serviceWith(entity, providerOf(txManager), false);

        assertTrue(service.deleteEntity(id));

        assertTrue(txManager.events.contains("begin"), "应开启事务: " + txManager.events);
        assertTrue(txManager.events.contains("commit"), "成功路径应提交: " + txManager.events);
        assertEquals(false, txManager.events.contains("rollback"), "成功路径不得回滚: " + txManager.events);
    }

    @Test
    void batchDeleteEntity_rollsBackWhenBatchDeleteSuccessThrows() {
        UUID id = UUID.randomUUID();
        FakeEntity entity = new FakeEntity(id);
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        // 让 batchDeleteSuccess 抛错（FailingHookService 的 deleteSuccess 只挂单条，这里另挂批量）
        FailingBatchService batchService = new FailingBatchService();
        when(mapper.selectListByIds(any())).thenReturn(List.of(entity));
        ReflectionTestUtils.setField(batchService, "mapper", mapper);
        ReflectionTestUtils.setField(batchService, "transactionManagerProvider", providerOf(txManager));

        assertThrows(IllegalStateException.class, () -> batchService.batchDeleteEntity(List.of(id)));

        // 主表批量删除已执行，但事务回滚
        verify(mapper).deleteBatchByIds(any());
        assertTrue(txManager.events.contains("rollback"), "批量关联清理失败必须回滚: " + txManager.events);
        assertEquals(false, txManager.events.contains("commit"), "失败路径不得提交: " + txManager.events);
    }

    /** 批量钩子抛错的 Service。 */
    static class FailingBatchService extends BaseServiceImpl<BaseMapper<FakeEntity>, FakeEntity> {
        @Override
        public void batchDeleteSuccess(List<FakeEntity> entities) {
            throw new IllegalStateException("批量关联清理失败（模拟）");
        }
    }

    @Test
    void deleteEntity_withoutSpringContainer_runsWithoutTransaction() {
        UUID id = UUID.randomUUID();
        FakeEntity entity = new FakeEntity(id);
        FailingHookService service = new FailingHookService();
        service.throwOnDeleteSuccess = false;
        ReflectionTestUtils.setField(service, "mapper", mapper);
        when(mapper.selectOneById(id)).thenReturn(entity);
        when(mapper.deleteById(id)).thenReturn(1);

        // 没有注入 transactionManagerProvider（纯单测）→ 直接执行，不 NPE、照常返回 true
        assertTrue(service.deleteEntity(id));
        verify(mapper).deleteById(id);
    }

    @Test
    void deleteEntity_withUnavailableTransactionManager_fallsBackToNoTransaction() {
        UUID id = UUID.randomUUID();
        FakeEntity entity = new FakeEntity(id);
        FailingHookService service = new FailingHookService();
        service.throwOnDeleteSuccess = false;
        ReflectionTestUtils.setField(service, "mapper", mapper);
        // provider 存在但取不到事务管理器（如容器未配置）→ 退化为无事务
        @SuppressWarnings("unchecked")
        ObjectProvider<org.springframework.transaction.PlatformTransactionManager> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        ReflectionTestUtils.setField(service, "transactionManagerProvider", provider);
        when(mapper.selectOneById(id)).thenReturn(entity);
        when(mapper.deleteById(id)).thenReturn(1);

        assertTrue(service.deleteEntity(id));
        verify(mapper).deleteById(id);
    }

    @Test
    void deleteEntity_doesNotCallMapperDeleteWhenCheckFails() {
        UUID missingId = UUID.randomUUID();
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        FailingHookService service = new FailingHookService();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        ReflectionTestUtils.setField(service, "transactionManagerProvider", providerOf(txManager));
        // selectOneById 返回 null → deleteCheck 抛 DATA_NOT_FOUND，不应执行 deleteById
        when(mapper.selectOneById(missingId)).thenReturn(null);

        assertThrows(Exception.class, () -> service.deleteEntity(missingId));
        verify(mapper, never()).deleteById(missingId);
    }
}
