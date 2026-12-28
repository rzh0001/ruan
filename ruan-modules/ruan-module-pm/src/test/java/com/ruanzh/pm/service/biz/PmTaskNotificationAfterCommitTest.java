package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.event.NotificationEventListener;
import com.ruanzh.message.service.impl.NotificationServiceImpl;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证 PM 通知发布链路在真实 Spring 事务代理下的 AFTER_COMMIT + @Async 语义：
 * 主业务提交后才落库、主业务回滚不投递、通知落库异常不回滚已提交主业务。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmTaskNotificationAfterCommitTest {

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
            executor.setThreadNamePrefix("pm-noti-async-test-");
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
        PmProjectMapper pmProjectMapper() {
            PmProjectMapper mapper = mock(PmProjectMapper.class);
            PmProject project = new PmProject();
            project.setId(UUID.randomUUID());
            project.setKey("PROJ");
            project.setName("项目");
            when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
            return mapper;
        }

        @Bean
        NotificationServiceImpl notificationService(SysNotificationMapper mapper,
                                                    ApplicationEventPublisher publisher) {
            return new NotificationServiceImpl(mapper, publisher);
        }

        @Bean
        NotificationEventListener notificationEventListener(NotificationServiceImpl service) {
            return new NotificationEventListener(service);
        }

        @Bean
        PmTaskNotificationPublisher pmTaskNotificationPublisher(NotificationServiceImpl service,
                                                               PmProjectMapper pmProjectMapper) {
            return new PmTaskNotificationPublisher(service, pmProjectMapper);
        }

        @Bean
        BusinessInvoker businessInvoker(PmTaskNotificationPublisher publisher) {
            return new BusinessInvoker(publisher);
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
        private final PmTaskNotificationPublisher publisher;

        BusinessInvoker(PmTaskNotificationPublisher publisher) {
            this.publisher = publisher;
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishAndCommit() {
            publisher.publishAssigned(task(), UUID.randomUUID(), UUID.randomUUID());
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishAndRollback() {
            publisher.publishAssigned(task(), UUID.randomUUID(), UUID.randomUUID());
            throw new IllegalStateException("业务主动回滚");
        }

        private static PmTask task() {
            PmTask task = new PmTask();
            task.setId(UUID.randomUUID());
            task.setProjectId(UUID.randomUUID());
            task.setNum(1);
            task.setTitle("指派任务");
            task.setAssigneeId(UUID.randomUUID());
            task.setReporterId(UUID.randomUUID());
            task.setVersion(0L);
            return task;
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
        when(mapper.insert(any())).thenReturn(1);

        context.getBean(BusinessInvoker.class).publishAndCommit();

        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
        verify(mapper, timeout(2000).times(2)).insert(any());
    }

    @Test
    void rollbackDoesNotDeliver() throws Exception {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        try {
            context.getBean(BusinessInvoker.class).publishAndRollback();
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

        context.getBean(BusinessInvoker.class).publishAndCommit();

        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
        verify(mapper, timeout(2000).atLeastOnce()).selectCountByQuery(any());
    }
}
