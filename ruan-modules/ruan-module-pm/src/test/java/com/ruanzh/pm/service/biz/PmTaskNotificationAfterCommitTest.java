package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.message.event.NotificationEventListener;
import com.ruanzh.message.service.impl.NotificationServiceImpl;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskCaseService;
import com.ruanzh.pm.service.PmTaskService;
import com.ruanzh.pm.service.PmTaskStandardService;
import com.ruanzh.pm.util.PmTaskNoAllocator;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PM 通知真实 Spring 事务代理契约：四类通知仅在业务提交后由通知平台异步落库；
 * 校验接收人、操作人排除、幂等键去重、中文文案与无敏感信息泄漏。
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
            executor.setCorePoolSize(1);
            executor.setMaxPoolSize(1);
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
        NotificationServiceImpl notificationService(SysNotificationMapper mapper,
                                                    ApplicationEventPublisher publisher) {
            return new NotificationServiceImpl(mapper, publisher);
        }

        @Bean
        NotificationEventListener notificationEventListener(NotificationServiceImpl service) {
            return new NotificationEventListener(service);
        }

        @Bean
        PmTaskNotificationPublisher pmTaskNotificationPublisher(NotificationServiceImpl service) {
            return new PmTaskNotificationPublisher(service);
        }

        @Bean
        BusinessInvoker businessInvoker(PmTaskNotificationPublisher publisher) {
            return new BusinessInvoker(publisher);
        }

        @Bean
        PmDeps pmDeps() {
            return new PmDeps();
        }

        @Bean
        PmTaskBizService pmTaskBizService(PmDeps deps, PmTaskNotificationPublisher publisher) {
            return new PmTaskBizService(deps.pmTaskService, deps.pmTaskMapper, deps.pmTaskStandardService,
                    deps.pmTaskCaseService, deps.pmTaskStandardMapper, deps.pmProjectMapper, deps.pmPlanMapper,
                    deps.pmProjectMemberMapper, deps.pmTaskNoAllocator, deps.pmTaskStateBizService,
                    deps.pmTaskStandardBizService, deps.pmTaskActivityBizService,
                    deps.pmTaskAttachmentBizService, deps.pmTaskActivityLog, deps.pmTaskViewAssembler,
                    deps.projectPermissionService, publisher, mock(com.ruanzh.sys.dao.SysAccountMapper.class));
        }
    }

    static class PmDeps {
        final PmTaskService pmTaskService = mock(PmTaskService.class);
        final PmTaskMapper pmTaskMapper = mock(PmTaskMapper.class);
        final PmTaskStandardService pmTaskStandardService = mock(PmTaskStandardService.class);
        final PmTaskCaseService pmTaskCaseService = mock(PmTaskCaseService.class);
        final PmTaskStandardMapper pmTaskStandardMapper = mock(PmTaskStandardMapper.class);
        final PmProjectMapper pmProjectMapper = mock(PmProjectMapper.class);
        final PmPlanMapper pmPlanMapper = mock(PmPlanMapper.class);
        final PmProjectMemberMapper pmProjectMemberMapper = mock(PmProjectMemberMapper.class);
        final PmTaskNoAllocator pmTaskNoAllocator = mock(PmTaskNoAllocator.class);
        final PmTaskStateBizService pmTaskStateBizService = mock(PmTaskStateBizService.class);
        final PmTaskStandardBizService pmTaskStandardBizService = mock(PmTaskStandardBizService.class);
        final PmTaskActivityBizService pmTaskActivityBizService = mock(PmTaskActivityBizService.class);
        final PmTaskAttachmentBizService pmTaskAttachmentBizService = mock(PmTaskAttachmentBizService.class);
        final PmTaskActivityLog pmTaskActivityLog = mock(PmTaskActivityLog.class);
        final PmTaskViewAssembler pmTaskViewAssembler = mock(PmTaskViewAssembler.class);
        final ProjectPermissionService projectPermissionService = mock(ProjectPermissionService.class);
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
        private final UUID taskId = UUID.randomUUID();
        private final UUID commentActivityId = UUID.randomUUID();
        private final UUID actorId = UUID.randomUUID();
        private final UUID assigneeId = UUID.randomUUID();
        private final UUID reporterId = UUID.randomUUID();

        BusinessInvoker(PmTaskNotificationPublisher publisher) {
            this.publisher = publisher;
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishFourEvents() {
            PmTask task = task();
            publisher.publishAssigned(task, actorId);
            publisher.publishCommented(task, actorId, commentActivityId);
            publisher.publishStatusChanged(task, actorId, "developing", "done", "开发中", "已完成");
            publisher.publishEdited(task, actorId, List.of("title"));
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishSameCommentTwice() {
            publisher.publishCommented(task(), actorId, commentActivityId);
            publisher.publishCommented(task(), actorId, commentActivityId);
        }

        @Transactional(rollbackFor = Exception.class)
        public void publishAndRollback() {
            publisher.publishAssigned(task(), actorId);
            throw new IllegalStateException("业务主动回滚");
        }

        private PmTask task() {
            PmTask task = new PmTask();
            task.setId(taskId);
            task.setProjectId(UUID.randomUUID());
            task.setNum(7);
            task.setTitle("修复登录问题");
            task.setDescription("SECRET-DESCRIPTION-DO-NOT-LEAK");
            task.setStatus("done");
            task.setAssigneeId(assigneeId);
            task.setReporterId(reporterId);
            task.setVersion(2L);
            return task;
        }

        UUID assigneeId() {
            return assigneeId;
        }

        UUID reporterId() {
            return reporterId;
        }

        UUID actorId() {
            return actorId;
        }
    }

    private void boot() {
        context = new AnnotationConfigApplicationContext(Config.class);
    }

    @Test
    void publishFourEvents_afterCommit_deliversAllTypesForExpectedRecipients() {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenReturn(0L);
        when(mapper.insert(any())).thenReturn(1);

        context.getBean(BusinessInvoker.class).publishFourEvents();

        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
        verify(mapper, timeout(5000).times(8)).insert(any());
        List<SysNotification> rows = org.mockito.Mockito.mockingDetails(mapper)
                .getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("insert"))
                .map(invocation -> (SysNotification) invocation.getArgument(0))
                .collect(Collectors.toList());
        assertEquals(8, rows.size());
        assertEquals(Set.of(
                        PmTaskNotificationPublisher.EVENT_ASSIGN,
                        PmTaskNotificationPublisher.EVENT_COMMENT,
                        PmTaskNotificationPublisher.EVENT_STATUS,
                        PmTaskNotificationPublisher.EVENT_EDIT),
                rows.stream().map(SysNotification::getEventType).collect(Collectors.toSet()));
        BusinessInvoker invoker = context.getBean(BusinessInvoker.class);
        assertEquals(Set.of(invoker.assigneeId(), invoker.reporterId()),
                rows.stream().map(SysNotification::getRecipientId).collect(Collectors.toSet()));
        assertFalse(rows.stream().map(SysNotification::getRecipientId).anyMatch(invoker.actorId()::equals),
                "操作人不得收到自己的通知");
        assertTrue(rows.stream().allMatch(row -> row.getTitle().matches(".*[\\u4e00-\\u9fff].*")),
                "通知标题必须为中文");
        assertTrue(rows.stream().allMatch(row -> row.getTargetUrl().startsWith("/pm/task/")),
                "通知跳转落点为独立详情页 /pm/task/{taskId}");
        assertTrue(rows.stream().allMatch(row -> "pm".equals(row.getCategory())));
        assertTrue(rows.stream().allMatch(row -> "in_app".equals(row.getChannel())));
        assertTrue(rows.stream().allMatch(row -> row.getPayloadJson().contains("taskId")));
        assertTrue(rows.stream().allMatch(row -> row.getPayloadJson().contains("projectId")));
        assertTrue(rows.stream().allMatch(row -> row.getPayloadJson().contains("\"event\"")));
        assertFalse(rows.stream().anyMatch(row -> row.getPayloadJson().contains("SECRET-DESCRIPTION-DO-NOT-LEAK")));
        assertFalse(rows.stream().anyMatch(row -> row.getPayloadJson().contains("SECRET-COMMENT-BODY")));
        assertFalse(rows.stream().anyMatch(row -> row.getPayloadJson().contains("口令")));
        assertEquals(4, rows.stream().map(SysNotification::getEventKey).distinct().count());
    }

    @Test
    void publishSameCommentTwice_afterCommit_deduplicatesByEventKeyPerRecipient() {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenReturn(0L, 0L, 1L, 1L);
        when(mapper.insert(any())).thenReturn(1);

        context.getBean(BusinessInvoker.class).publishSameCommentTwice();

        verify(mapper, timeout(5000).times(2)).insert(any());
        verify(mapper, timeout(5000).times(4)).selectCountByQuery(any());
        verify(mapper, times(2)).insert(any());
    }

    @Test
    void rollback_doesNotDeliver() throws Exception {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        try {
            context.getBean(BusinessInvoker.class).publishAndRollback();
        } catch (IllegalStateException expected) {
            // 业务主动回滚
        }
        Thread.sleep(200);
        verify(mapper, never()).insert(any());
    }

    @Test
    void deliveryFailure_doesNotPropagateToCommittedBusiness() {
        boot();
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenThrow(new RuntimeException("模拟通知落库失败"));

        context.getBean(BusinessInvoker.class).publishFourEvents();

        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
        verify(mapper, timeout(5000).atLeastOnce()).selectCountByQuery(any());
    }

    @Test
    void realServiceChangeStatus_afterCommit_deliversStatusNotification() {
        boot();
        PmDeps deps = context.getBean(PmDeps.class);
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        when(mapper.selectCountByQuery(any())).thenReturn(0L);
        when(mapper.insert(any())).thenReturn(1);

        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        UUID reporterId = UUID.randomUUID();
        when(deps.pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, projectId, assigneeId, reporterId, PmStatus.BACKLOG, 1L),
                        task(taskId, projectId, assigneeId, reporterId, PmStatus.DONE, 2L));
        when(deps.projectPermissionService.requireCurrentAccountId()).thenReturn(actorId);
        when(deps.projectPermissionService.permissionsOf(actorId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_EDIT));
        when(deps.projectPermissionService.roleCodeOf(actorId, projectId))
                .thenReturn(PmPermissionCodes.ROLE_PROJECT_ADMIN);
        when(deps.pmTaskStateBizService.effectiveStates(projectId)).thenReturn(List.of(
                state(PmStatus.BACKLOG, "待规划"), state(PmStatus.DONE, "已完成")));
        when(deps.pmTaskActivityLog.append(any(), any(), anyString(), any(), any(), any(), any()))
                .thenReturn(new PmTaskActivity());

        UpdateChain<PmTask> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            context.getBean(PmTaskBizService.class).changeStatus(taskId,
                    new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null));
        }

        verify(mapper, timeout(5000).times(2)).insert(argThat(row -> row instanceof SysNotification n
                && PmTaskNotificationPublisher.EVENT_STATUS.equals(n.getEventType())
                && "pm".equals(n.getCategory())
                && "任务状态已变更".equals(n.getTitle())
                && n.getPayloadJson().contains("fromStatus")
                && n.getPayloadJson().contains("toStatus")
                && (assigneeId.equals(n.getRecipientId()) || reporterId.equals(n.getRecipientId()))));
        verify(mapper, never()).insert(argThat(row -> row instanceof SysNotification n
                && actorId.equals(n.getRecipientId())));
        assertEquals(1, context.getBean(RecordingTxManager.class).commits);
    }

    @Test
    void realServiceChangeStatus_conflict_rollsBackWithoutNotification() {
        boot();
        PmDeps deps = context.getBean(PmDeps.class);
        SysNotificationMapper mapper = context.getBean(SysNotificationMapper.class);
        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        UUID reporterId = UUID.randomUUID();
        when(deps.pmTaskMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(task(taskId, projectId, assigneeId, reporterId, PmStatus.BACKLOG, 1L));
        when(deps.projectPermissionService.requireCurrentAccountId()).thenReturn(actorId);
        when(deps.projectPermissionService.permissionsOf(actorId, projectId))
                .thenReturn(Set.of(PmPermissionCodes.TASK_EDIT));
        when(deps.projectPermissionService.roleCodeOf(actorId, projectId))
                .thenReturn(PmPermissionCodes.ROLE_PROJECT_ADMIN);
        when(deps.pmTaskStateBizService.effectiveStates(projectId)).thenReturn(List.of(
                state(PmStatus.BACKLOG, "待规划"), state(PmStatus.DONE, "已完成")));

        UpdateChain<PmTask> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTask.class)).thenReturn(chain);
            assertThrows(BusinessException.class, () -> context.getBean(PmTaskBizService.class)
                    .changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.DONE, 1L, null, null, null)));
        }

        assertEquals(1, context.getBean(RecordingTxManager.class).rollbacks);
        verify(mapper, never()).insert(any());
    }

    private static PmTask task(UUID taskId, UUID projectId, UUID assigneeId, UUID reporterId,
                               String status, long version) {
        PmTask task = new PmTask();
        task.setId(taskId);
        task.setProjectId(projectId);
        task.setNum(7);
        task.setType(PmStatus.TYPE_TASK);
        task.setTitle("修复登录问题");
        task.setStatus(status);
        task.setPriority(3);
        task.setAssigneeId(assigneeId);
        task.setReporterId(reporterId);
        task.setVersion(version);
        return task;
    }

    private static PmTaskStateVO state(String code, String name) {
        return new PmTaskStateVO(UUID.randomUUID(), null, code, name, "#fff", "todo", 1,
                null, null, null, null, 0L);
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmTask> chainMock(boolean updated) {
        UpdateChain<PmTask> chain = mock(UpdateChain.class);
        when(chain.set(any(QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }
}
