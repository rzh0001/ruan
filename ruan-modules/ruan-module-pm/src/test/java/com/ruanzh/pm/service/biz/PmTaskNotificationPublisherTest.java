package com.ruanzh.pm.service.biz;

import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.pm.entity.PmTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * PM 任务通知发布器单测：四类事件契约、接收人去重与排除操作人、幂等键、中文文案、
 * 最小非敏感载荷、跳转地址与发布失败隔离。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class PmTaskNotificationPublisherTest {

    @Mock
    private NotificationService notificationService;

    private PmTaskNotificationPublisher publisher;
    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID activityId = UUID.randomUUID();
    private final UUID accountA = UUID.randomUUID();
    private final UUID accountB = UUID.randomUUID();
    private final UUID accountC = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        publisher = new PmTaskNotificationPublisher(notificationService);
    }

    @Test
    void publishAssigned_usesNewAssigneeAndMinimalPayload() {
        publisher.publishAssigned(task(accountB, accountA), accountA);

        NotificationPublishCommand command = captureOne();
        assertEquals(List.of(accountB), List.copyOf(command.recipients()), "包含新执行人并排除操作人");
        assertEquals(PmTaskNotificationPublisher.CATEGORY, command.category());
        assertEquals(PmTaskNotificationPublisher.EVENT_ASSIGN, command.eventType());
        assertEquals(PmTaskNotificationPublisher.TARGET_TYPE_TASK, command.targetType());
        assertEquals(taskId, command.targetId());
        assertEquals("/pm/task/" + taskId, command.targetUrl());
        assertEquals(accountA, command.actorId());
        assertEquals(Set.of("taskId", "projectId", "event"), command.payload().keySet());
        assertEquals(taskId.toString(), command.payload().get("taskId"));
        assertEquals(projectId.toString(), command.payload().get("projectId"));
        assertEquals(PmTaskNotificationPublisher.EVENT_ASSIGN, command.payload().get("event"));
        assertEquals("任务已指派", command.title());
        assertTrue(command.content().contains("修复登录问题"));
        assertEquals("pm-task:assign:" + taskId + ":2:" + accountA, command.eventKey());
    }

    @Test
    void recipientsOf_includesAssigneeAndReporter_deduplicatesAndExcludesActor() {
        assertEquals(List.of(accountB, accountC),
                PmTaskNotificationPublisher.recipientsOf(task(accountB, accountC), accountA));
        assertEquals(List.of(accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountB, accountB), accountC));
        assertEquals(List.of(accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountB, accountA), accountA));
        assertEquals(List.of(accountA, accountB),
                PmTaskNotificationPublisher.recipientsOf(task(accountA, accountB), null));
    }

    @Test
    void publishCommented_usesActivityKey_andNeverLeaksCommentOrDescription() {
        PmTask task = task(accountA, accountB);
        task.setDescription("SECRET-COMMENT-BODY-123456");

        publisher.publishCommented(task, accountB, activityId);

        NotificationPublishCommand command = captureOne();
        assertEquals(List.of(accountA), List.copyOf(command.recipients()));
        assertEquals(PmTaskNotificationPublisher.EVENT_COMMENT, command.eventType());
        assertEquals("任务有新评论", command.title());
        assertTrue(command.content().contains("有新评论"));
        assertFalse(command.content().contains("SECRET-COMMENT-BODY-123456"));
        assertFalse(command.payload().containsValue("SECRET-COMMENT-BODY-123456"));
        assertEquals("pm-task:comment:" + taskId + ":" + activityId + ":" + accountB, command.eventKey());
    }

    @Test
    void publishCommented_withoutActivity_skipsPublish() {
        publisher.publishCommented(task(accountA, accountB), accountB, null);

        verify(notificationService, never()).publish(any());
    }

    @Test
    void publishStatusChanged_writesChineseLabelsAndStatusPayload() {
        publisher.publishStatusChanged(task(accountA, accountB), accountB,
                "developing", "done", "开发中", "已完成");

        NotificationPublishCommand command = captureOne();
        assertEquals(List.of(accountA), List.copyOf(command.recipients()));
        assertEquals(PmTaskNotificationPublisher.EVENT_STATUS, command.eventType());
        assertEquals("任务状态已变更", command.title());
        assertTrue(command.content().contains("开发中"));
        assertTrue(command.content().contains("已完成"));
        assertEquals("developing", command.payload().get("fromStatus"));
        assertEquals("done", command.payload().get("toStatus"));
        assertEquals(PmTaskNotificationPublisher.EVENT_STATUS, command.payload().get("event"));
        assertEquals("pm-task:status:" + taskId + ":2:" + accountB, command.eventKey());
    }

    @Test
    void publishStatusChanged_whenLabelsMissing_fallsBackToCodes() {
        publisher.publishStatusChanged(task(accountA, accountB), accountB,
                "developing", "done", " ", null);

        NotificationPublishCommand command = captureOne();
        assertTrue(command.content().contains("developing"));
        assertTrue(command.content().contains("done"));
    }

    @Test
    void publishEdited_usesChineseFieldLabelsAndStablePayload() {
        publisher.publishEdited(task(accountA, accountB), accountB,
                List.of("title", "priority", "unknownField"));

        NotificationPublishCommand command = captureOne();
        assertEquals(PmTaskNotificationPublisher.EVENT_EDIT, command.eventType());
        assertEquals("任务已更新", command.title());
        assertTrue(command.content().contains("标题"));
        assertTrue(command.content().contains("优先级"));
        assertEquals(List.of("title", "priority", "unknownField"),
                command.payload().get("changedFields"));
        assertFalse(command.payload().containsKey("description"));
        assertEquals("pm-task:edit:" + taskId + ":2:" + accountB, command.eventKey());
    }

    @Test
    void repeatedSameAction_producesStableIdempotencyKey() {
        PmTask task = task(accountA, accountB);
        publisher.publishEdited(task, accountB, List.of("title"));
        publisher.publishEdited(task, accountB, List.of("title"));

        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService, times(2)).publish(captor.capture());
        assertEquals(captor.getAllValues().get(0).eventKey(), captor.getAllValues().get(1).eventKey());
        assertTrue(captor.getValue().eventKey().length() <= 128);
    }

    @Test
    void allEventKeys_matchFormatAndStayWithinPlatformLimit() {
        PmTask createTask = task(accountA, accountB);
        createTask.setVersion(null);
        publisher.publishAssigned(createTask, accountB);
        publisher.publishCommented(task(accountA, accountB), accountB, activityId);
        publisher.publishStatusChanged(task(accountA, accountB), accountB,
                "developing", "done", "开发中", "已完成");
        publisher.publishEdited(task(accountA, accountB), accountB, List.of("title"));

        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService, times(4)).publish(captor.capture());
        List<NotificationPublishCommand> commands = captor.getAllValues();
        assertEquals("pm-task:assign:" + taskId + ":0:" + accountB, commands.get(0).eventKey());
        assertEquals("pm-task:comment:" + taskId + ":" + activityId + ":" + accountB,
                commands.get(1).eventKey());
        assertEquals("pm-task:status:" + taskId + ":2:" + accountB, commands.get(2).eventKey());
        assertEquals("pm-task:edit:" + taskId + ":2:" + accountB, commands.get(3).eventKey());
        assertTrue(commands.stream().allMatch(command -> command.eventKey().length() <= 128),
                "eventKey 不得超出平台 128 字符上限");
    }

    @Test
    void publishEdited_toleratesNullListAndNullEntries() {
        publisher.publishEdited(task(accountA, accountB), accountB, null);
        publisher.publishEdited(task(accountA, accountB), accountB,
                java.util.Arrays.asList("title", null, " ", "priority"));

        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService, times(2)).publish(captor.capture());
        assertEquals(List.of(), captor.getAllValues().get(0).payload().get("changedFields"));
        assertEquals(List.of("title", "priority"),
                captor.getAllValues().get(1).payload().get("changedFields"));
    }

    @Test
    void differentCommentActivities_produceDifferentIdempotencyKeys() {
        PmTask task = task(accountA, accountB);
        publisher.publishCommented(task, accountB, activityId);
        publisher.publishCommented(task, accountB, UUID.randomUUID());

        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService, times(2)).publish(captor.capture());
        assertFalse(captor.getAllValues().get(0).eventKey().equals(captor.getAllValues().get(1).eventKey()));
    }

    @Test
    void onlyActorAsRecipient_doesNotPublish() {
        publisher.publishAssigned(task(accountA, accountA), accountA);
        publisher.publishCommented(task(null, accountA), accountA, activityId);
        publisher.publishEdited(task(null, null), accountA, List.of("title"));

        verify(notificationService, never()).publish(any());
    }

    @Test
    void publishFailure_isIsolatedFromBusinessCaller() {
        doThrow(new IllegalStateException("模拟通知发布故障"))
                .when(notificationService).publish(any());

        publisher.publishAssigned(task(accountA, accountB), accountB);

        verify(notificationService).publish(any());
    }

    @Test
    void longAndEmojiText_isTruncatedWithinPlatformLimits() {
        PmTask task = task(accountA, accountB);
        task.setTitle("😀".repeat(200));

        publisher.publishStatusChanged(task, accountB, "developing", "done",
                "开发中".repeat(100), "已完成".repeat(100));

        NotificationPublishCommand command = captureOne();
        assertTrue(command.title().length() <= 128);
        assertTrue(command.content().length() <= 512);
        assertTrue(command.content().endsWith("…"));
        assertFalse(Character.isHighSurrogate(command.content().charAt(command.content().length() - 2)));
    }

    private NotificationPublishCommand captureOne() {
        ArgumentCaptor<NotificationPublishCommand> captor =
                ArgumentCaptor.forClass(NotificationPublishCommand.class);
        verify(notificationService).publish(captor.capture());
        return captor.getValue();
    }

    private PmTask task(UUID assigneeId, UUID reporterId) {
        PmTask task = new PmTask();
        task.setId(taskId);
        task.setProjectId(projectId);
        task.setNum(7);
        task.setTitle("修复登录问题");
        task.setDescription("不应进入通知的描述");
        task.setStatus("developing");
        task.setAssigneeId(assigneeId);
        task.setReporterId(reporterId);
        task.setVersion(2L);
        return task;
    }
}
