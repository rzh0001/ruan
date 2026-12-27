package com.ruanzh.message.event;

import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证 {@code @TransactionalEventListener(AFTER_COMMIT)} + {@code @Async} 真实 Spring 代理行为：
 * 提交后异步投递、回滚不投递、投递异常不影响主业务提交。
 */
class NotificationAfterCommitAsyncTest {

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
    }

    @Configuration
    @EnableAsync(proxyTargetClass = true)
    @EnableTransactionManagement
    @EnableAspectJAutoProxy
    static class Config {

        @Bean(name = "applicationTaskExecutor")
        ThreadPoolTaskExecutor applicationTaskExecutor() {
            ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(2);
            executor.setMaxPoolSize(2);
            executor.setThreadNamePrefix("noti-async-test-");
            executor.initialize();
            return executor;
        }

        @Bean
        RecordingTxManager transactionManager() {
            return new RecordingTxManager();
        }

        @Bean
        SysNotificationMapper notificationMapper() {
            return mock(SysNotificationMapper.class);
        }

        @Bean
        NotificationServiceImpl notificationService(SysNotificationMapper mapper,
                                                   org.springframework.context.ApplicationEventPublisher publisher) {
            return new NotificationServiceImpl(mapper, publisher);
        }

        @Bean
        NotificationEventListener notificationEventListener(NotificationServiceImpl service) {
            return new NotificationEventListener(service);
        }

        @Bean
        BusinessInvoker businessInvoker(NotificationServiceImpl notificationService) {
            return new BusinessInvoker(notificationService);
        }
    }

    static class RecordingTxManager extends AbstractPlatformTransactionManager {
        int commits;
        int rollbacks;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, org.springframework.transaction.TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            commits++;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rollbacks++;
        }
    }

    static class BusinessInvoker {
        private final NotificationServiceImpl notificationService;

        BusinessInvoker(NotificationServiceImpl notificationService) {
            this.notificationService = notificationService;
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishAndCommit() {
            notificationService.publish(new NotificationPublishCommand(
                    List.of(UUID.randomUUID()), "pm", "pm.task.assigned", "任务",
                    null, null, null, null, null, null, "tx-key-1", null));
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishAndRollback() {
            notificationService.publish(new NotificationPublishCommand(
                    List.of(UUID.randomUUID()), "pm", "pm.task.assigned", "任务",
                    null, null, null, null, null, null, "tx-key-rollback", null));
            throw new IllegalStateException("业务主动回滚");
        }
    }

    private void boot() {
        context = new AnnotationConfigApplicationContext(Config.class);
    }

    @Test
    void publishesOnlyAfterCommitOnAsyncExecutorThread() {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenReturn(0L);
        when(mapper.insert(any())).thenAnswer(inv -> {
            assertTrue(Thread.currentThread().getName().startsWith("noti-async-test-"),
                    "落库必须在 @Async 线程执行，实际: " + Thread.currentThread().getName());
            return 1;
        });

        BusinessInvoker invoker = context.getBean(BusinessInvoker.class);
        invoker.publishAndCommit();
        RecordingTxManager txManager = context.getBean(RecordingTxManager.class);
        assertEquals(1, txManager.commits);
        verify(mapper, timeout(2000)).insert(any());
    }

    @Test
    void rollbackDoesNotDeliver() throws Exception {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        BusinessInvoker invoker = context.getBean(BusinessInvoker.class);
        try {
            invoker.publishAndRollback();
        } catch (IllegalStateException expected) {
            // expected
        }
        Thread.sleep(200);
        verify(mapper, never()).insert(any());
    }

    @Test
    void deliveryFailureDoesNotPropagateToCallerAfterCommit() {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenThrow(new RuntimeException("simulated db outage"));
        BusinessInvoker invoker = context.getBean(BusinessInvoker.class);
        invoker.publishAndCommit();
        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
        verify(mapper, timeout(2000)).selectCountByQuery(any());
    }

    @Test
    void listenerAnnotationContractIsAfterCommitAndAsync() throws Exception {
        Method method = NotificationEventListener.class
                .getDeclaredMethod("onNotificationPublish", NotificationPublishEvent.class);
        org.springframework.transaction.event.TransactionalEventListener ann =
                method.getAnnotation(org.springframework.transaction.event.TransactionalEventListener.class);
        assertEquals(org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT, ann.phase());
        assertTrue(ann.fallbackExecution());
        assertTrue(method.isAnnotationPresent(org.springframework.scheduling.annotation.Async.class));
    }
}
