package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskNotificationPublisher} 单测：事件目录、接收人去重与排除操作人、
 * 幂等键、站内 targetUrl、文案/payload 裁剪与通知失败隔离。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskNotificationPublisherTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private PmProjectMapper pmProjectMapper;

    private PmTaskNotificationPublisher publisher;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID activityId = UUID.randomUUID();
    private final UUID accountA = UUID.randomUUID();
    private final UUID accountB = UUID.randomUUID();
    private final UUID accountC = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        publisher = new PmTaskNotificationPublisher(notificationService, pmProjectMapper);
        PmProject project = new PmProject();
        project.setId(projectId);
        project.setKey("PROJ");
        project.setName("项目");
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
    }

    private PmTask task(UUID assigneeId, UUID reporterId) {
        PmTask task = new PmTask();
        task.setId(taskId);
        task.setProjectId(projectId);
        task.setNum(7);
        task.setTitle("修复登录问题");
        task.setStatus("developing");
        task.setAssigneeId(assigneeId);
        task.setReporterId(reporterId);
        task.setVersion(1L);
        return task;
    }

    private NotificationPublishCommand captureCommand() {
        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService).publish(captor.capture());
        return captor.getValue();
    }

    @Test
    void publishAssigned_buildsCompleteCommandAndExcludesActor() {
        publisher.publishAssigned(task(accountA, accountB), accountA, activityId);

        NotificationPublishCommand command = captureCommand();
        assertEquals(List.of(accountB), List.copyOf(command.recipients()));
        assertEquals("pm", command.category());
        assertEquals("pm.task.assigned", command.eventType());
        assertEquals("task", command.targetType());
        assertEquals(taskId, command.targetId());
        assertEquals("/pm/task/" + taskId, command.targetUrl());
        assertEquals(accountA, command.actorId());
        assertEquals("pm.task.assigned:" + activityId, command.eventKey());
        assertEquals("in_app", command.channel());
        assertTrue(command.title().contains("指派"));
        assertTrue(command.content().contains("PROJ-7"));
        assertTrue(command.content().contains("修复登录问题"));
        assertEquals("PROJ", command.payload().get("projectKey"));
        assertEquals("PROJ-7", command.payload().get("taskKey"));
        assertEquals(taskId.toString(), command.payload().get("taskId"));
    }

    @Test
    void recipientsOf_excludesActorAndDeduplicates() {
        assertEquals(List.of(accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountA, accountB), accountA));
        assertEquals(List.of(accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountB, accountA), accountA));
        assertEquals(List.of(accountA),
                PmTaskNotificationPublisher.recipientsOf(task(accountA, accountA), accountC));
        assertEquals(List.of(accountA, accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountA, accountB), accountC));
        assertEquals(List.of(accountA, accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountA, accountB), null));
    }

    @Test
    void publishCommented_whenAssigneeEqualsReporter_deliversSingleNotification() {
        publisher.publishCommented(task(accountA, accountA), accountB, activityId);

        NotificationPublishCommand command = captureCommand();
        assertEquals(List.of(accountA), List.copyOf(command.recipients()));
        assertEquals("pm.task.commented", command.eventType());
        assertEquals("/pm/task/" + taskId, command.targetUrl());
        assertTrue(command.content().contains("评论"));
    }

    @Test
    void publishStatusChanged_containsStatusLabelsAndPayload() {
        publisher.publishStatusChanged(task(accountA, accountB), accountA, activityId,
                "开发中", "已完成", "developing", "done");

        NotificationPublishCommand command = captureCommand();
        assertEquals("pm.task.status_changed", command.eventType());
        assertTrue(command.content().contains("开发中"));
        assertTrue(command.content().contains("已完成"));
        assertEquals("developing", command.payload().get("fromStatus"));
        assertEquals("done", command.payload().get("toStatus"));
        assertEquals(List.of(accountB), List.copyOf(command.recipients()));
    }

    @Test
    void publishStatusChanged_whenLabelsMissing_fallsBackToCodes() {
        publisher.publishStatusChanged(task(accountA, accountB), accountB, activityId,
                null, " ", "developing", "done");

        NotificationPublishCommand command = captureCommand();
        assertTrue(command.content().contains("developing"));
        assertTrue(command.content().contains("done"));
        assertEquals(List.of(accountA), List.copyOf(command.recipients()));
    }

    @Test
    void publishEdited_containsChineseFieldLabelsAndPayload() {
        publisher.publishEdited(task(accountA, accountB), accountA, activityId,
                List.of("title", "priority", "unknownField"));

        NotificationPublishCommand command = captureCommand();
        assertEquals("pm.task.edited", command.eventType());
        assertTrue(command.content().contains("标题"));
        assertTrue(command.content().contains("优先级"));
        assertTrue(command.content().contains("unknownField"));
        assertEquals(List.of("title", "priority", "unknownField"),
                command.payload().get("changedFields"));
    }

    @Test
    void publishEdited_whenNoFieldCodes_usesGenericSuffix() {
        publisher.publishEdited(task(accountA, accountB), accountA, activityId, List.of());

        NotificationPublishCommand command = captureCommand();
        assertTrue(command.content().endsWith("已更新。"));
    }

    @Test
    void publish_whenOnlyActorIsRecipient_doesNotPublish() {
        publisher.publishAssigned(task(accountA, null), accountA, activityId);
        publisher.publishCommented(task(null, accountA), accountA, activityId);
        publisher.publishEdited(task(null, null), accountA, activityId, List.of("title"));

        verify(notificationService, never()).publish(any());
    }

    @Test
    void publish_whenNotificationServiceThrows_doesNotPropagate() {
        doThrow(new IllegalStateException("simulated publish outage"))
                .when(notificationService).publish(any());

        publisher.publishAssigned(task(accountA, accountB), accountA, activityId);

        verify(notificationService).publish(any());
    }

    @Test
    void publish_longTaskTitle_truncatesCommandTextWithinLimits() {
        PmTask task = task(accountA, accountB);
        task.setTitle("长".repeat(500));

        publisher.publishStatusChanged(task, accountA, activityId,
                "开发中".repeat(80), "已完成".repeat(80), "developing", "done");

        NotificationPublishCommand command = captureCommand();
        assertTrue(command.title().codePointCount(0, command.title().length()) <= 128);
        assertTrue(command.content().codePointCount(0, command.content().length()) <= 512);
        assertTrue(command.content().endsWith("…"));
        assertFalse(command.content().contains("长".repeat(81)));
    }

    @Test
    void publish_emojiTitle_truncatesWithinUtf16LengthWithoutSplittingSurrogatePair() {
        PmTask task = task(accountA, accountB);
        task.setTitle("😀".repeat(100));

        publisher.publishEdited(task, accountA, activityId, List.of("title"));

        NotificationPublishCommand command = captureCommand();
        assertTrue(command.title().length() <= 128);
        assertTrue(command.content().length() <= 512);
        assertFalse(Character.isHighSurrogate(command.content().charAt(command.content().length() - 2)));
    }

    @Test
    void publish_missingActivity_usesTaskVersionInEventKey() {
        publisher.publishAssigned(task(accountA, accountB), accountA, null);

        NotificationPublishCommand command = captureCommand();
        assertEquals("pm.task.assigned:" + taskId + ":1", command.eventKey());
    }

    @Test
    void publish_sameActivityTwice_producesSameIdempotencyKey() {
        publisher.publishCommented(task(accountA, accountB), accountC, activityId);
        publisher.publishCommented(task(accountA, accountB), accountC, activityId);

        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService, org.mockito.Mockito.times(2)).publish(captor.capture());
        assertEquals(captor.getAllValues().get(0).eventKey(), captor.getAllValues().get(1).eventKey());
    }

    @Test
    void publish_missingProject_fallsBackToNumericTaskKeyWithoutProjectKeyPayload() {
        when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);

        publisher.publishEdited(task(accountA, accountB), accountA, activityId, List.of("title"));

        NotificationPublishCommand command = captureCommand();
        assertEquals("#7", command.payload().get("taskKey"));
        assertFalse(command.payload().containsKey("projectKey"));
        assertNotNull(command.targetUrl());
    }
}
