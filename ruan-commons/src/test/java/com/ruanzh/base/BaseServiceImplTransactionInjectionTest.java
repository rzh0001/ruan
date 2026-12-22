package com.ruanzh.base;

import com.mybatisflex.core.BaseMapper;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Spring 容器注入契约：{@link BaseServiceImpl#setTransactionManagerProvider(ObjectProvider)} 标注
 * {@code @Autowired(required = false)}，容器中存在 {@code PlatformTransactionManager} 时会被注入
 * （之后 deleteEntity 才能走事务）；不存在时 setter 不被调用、删除退化为无事务执行。
 */
class BaseServiceImplTransactionInjectionTest {

    static class FakeEntity {
        private UUID id;

        FakeEntity(UUID id) {
            this.id = id;
        }

        public UUID getId() {
            return id;
        }
    }

    interface FakeMapper extends BaseMapper<FakeEntity> {
    }

    /** 记录 begin/commit/rollback 的内存事务管理器（无真实数据源）。 */
    static class RecordingTxManager extends AbstractPlatformTransactionManager {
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

    static class ContainerServiceImpl extends BaseServiceImpl<FakeMapper, FakeEntity> {
        boolean hookCalled;

        @Override
        public void deleteSuccess(FakeEntity entity) {
            hookCalled = true;
        }
    }

    @Configuration
    static class TxConfig {
        @Bean
        RecordingTxManager transactionManager() {
            return new RecordingTxManager();
        }

        @Bean
        FakeMapper fakeMapper() {
            return org.mockito.Mockito.mock(FakeMapper.class);
        }

        @Bean
        ContainerServiceImpl containerServiceImpl() {
            return new ContainerServiceImpl();
        }
    }

    @Test
    void springContext_injectsTransactionManagerProviderAndDeleteRunsInTransaction() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(TxConfig.class)) {
            ContainerServiceImpl service = context.getBean(ContainerServiceImpl.class);
            RecordingTxManager txManager = context.getBean(RecordingTxManager.class);
            FakeMapper mapper = context.getBean(FakeMapper.class);
            assertNotNull(service);
            assertNotNull(service.getMapper(), "mapper 应已被注入");

            UUID id = UUID.randomUUID();
            org.mockito.Mockito.when(mapper.selectOneById(id)).thenReturn(new FakeEntity(id));
            org.mockito.Mockito.when(mapper.deleteById(id)).thenReturn(1);
            assertTrue(service.deleteEntity(id), "删除应成功");
            assertTrue(service.hookCalled, "deleteSuccess 钩子应被调用");
            assertTrue(txManager.events.contains("begin"), "deleteEntity 应开启事务: " + txManager.events);
            assertTrue(txManager.events.contains("commit"), "deleteEntity 应提交事务: " + txManager.events);
            assertEquals(false, txManager.events.contains("rollback"), "成功路径不得回滚: " + txManager.events);
        }
    }
}
