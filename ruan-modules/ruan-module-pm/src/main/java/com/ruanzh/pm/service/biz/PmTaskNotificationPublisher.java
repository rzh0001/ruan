package com.ruanzh.pm.service.biz;

import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.pm.entity.PmTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * PM 任务业务通知发布器：组装 {@link NotificationPublishCommand} 并统一调用通知中心
 * {@link NotificationService#publish(NotificationPublishCommand)}，由通知平台在业务事务
 * AFTER_COMMIT 后异步幂等落库。
 *
 * <p>接收人固定为任务执行人 + 报告人，去重后排除当前操作人；指派/转派使用写后任务快照，
 * 因此新执行人自动进入接收人集合。事件载荷只保留任务、项目、事件及必要的非敏感状态字段，
 * 不携带任务描述、评论正文、会话内容或凭据。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmTaskNotificationPublisher {

    /** 通知分类：PM。 */
    public static final String CATEGORY = "pm";
    /** 事件：任务指派。 */
    public static final String EVENT_ASSIGN = "pm.task.assign";
    /** 事件：任务评论。 */
    public static final String EVENT_COMMENT = "pm.task.comment";
    /** 事件：任务状态变更。 */
    public static final String EVENT_STATUS = "pm.task.status";
    /** 事件：任务普通编辑。 */
    public static final String EVENT_EDIT = "pm.task.edit";
    /** 跳转对象类型：任务。 */
    public static final String TARGET_TYPE_TASK = "task";
    /** 任务通知落点前缀：独立详情页 {@code /pm/task/{taskId}}（发布时按任务拼接）。 */
    public static final String TARGET_URL_PREFIX = "/pm/task/";
    /** 通知通道：站内。 */
    public static final String CHANNEL = NotificationPublishCommand.DEFAULT_CHANNEL;

    private static final String EVENT_KEY_PREFIX = "pm-task";
    private static final int MAX_TITLE_LENGTH = 128;
    private static final int MAX_CONTENT_LENGTH = 512;
    private static final int TASK_TITLE_SNIPPET_MAX = 80;

    private static final Map<String, String> FIELD_LABELS = Map.ofEntries(
            Map.entry("title", "标题"),
            Map.entry("description", "描述"),
            Map.entry("type", "类型"),
            Map.entry("priority", "优先级"),
            Map.entry("assigneeId", "执行人"),
            Map.entry("parentId", "父任务"),
            Map.entry("planId", "所属计划"),
            Map.entry("estimate", "估点"));

    private final NotificationService notificationService;

    /**
     * 发布指派通知。调用方传入写后任务快照，确保转派时接收人包含新执行人。
     *
     * @param task    写后任务快照
     * @param actorId 操作人账户 ID
     */
    public void publishAssigned(PmTask task, UUID actorId) {
        publishSafely(task, EVENT_ASSIGN, () -> {
            if (task == null || task.getId() == null) {
                return;
            }
            publish(task, actorId, EVENT_ASSIGN, "任务已指派",
                    summary -> summary + "已指派，请及时查看处理。", Map.of(),
                    updateEventKey(task, actorId, "assign"));
        });
    }

    /**
     * 发布评论通知。评论不递增任务版本，幂等键采用评论活动 ID，确保多次评论各自投递。
     *
     * @param task       任务快照
     * @param actorId    评论人账户 ID
     * @param activityId 评论活动 ID
     */
    public void publishCommented(PmTask task, UUID actorId, UUID activityId) {
        publishSafely(task, EVENT_COMMENT, () -> {
            if (task == null || task.getId() == null || activityId == null) {
                return;
            }
            publish(task, actorId, EVENT_COMMENT, "任务有新评论",
                    summary -> summary + "有新评论，请查看任务。", Map.of(),
                    commentEventKey(task, actorId, activityId));
        });
    }

    /**
     * 发布状态变更通知。
     *
     * @param task           写后任务快照
     * @param actorId        操作人账户 ID
     * @param fromStatus     旧状态 code
     * @param toStatus       新状态 code
     * @param fromStatusName 旧状态显示名（空时回退 code）
     * @param toStatusName   新状态显示名（空时回退 code）
     */
    public void publishStatusChanged(PmTask task, UUID actorId, String fromStatus, String toStatus,
                                     String fromStatusName, String toStatusName) {
        publishSafely(task, EVENT_STATUS, () -> {
            if (task == null || task.getId() == null) {
                return;
            }
            Map<String, Object> extra = new LinkedHashMap<>();
            extra.put("fromStatus", fromStatus);
            extra.put("toStatus", toStatus);
            String fromLabel = textOrFallback(fromStatusName, fromStatus, "未知状态");
            String toLabel = textOrFallback(toStatusName, toStatus, "未知状态");
            publish(task, actorId, EVENT_STATUS, "任务状态已变更",
                    summary -> summary + "状态由「" + fromLabel + "」变更为「" + toLabel + "」。",
                    extra, updateEventKey(task, actorId, "status"));
        });
    }

    /**
     * 发布普通编辑通知。
     *
     * @param task          写后任务快照
     * @param actorId       操作人账户 ID
     * @param changedFields 实际变化的字段 code
     */
    public void publishEdited(PmTask task, UUID actorId, List<String> changedFields) {
        publishSafely(task, EVENT_EDIT, () -> {
            if (task == null || task.getId() == null) {
                return;
            }
            List<String> fields = new ArrayList<>();
            if (changedFields != null) {
                for (String field : changedFields) {
                    if (field != null && !field.isBlank()) {
                        fields.add(field);
                    }
                }
            }
            List<String> immutableFields = List.copyOf(fields);
            Map<String, Object> extra = new LinkedHashMap<>();
            extra.put("changedFields", immutableFields);
            List<String> labels = new ArrayList<>();
            for (String field : immutableFields) {
                labels.add(FIELD_LABELS.getOrDefault(field, field));
            }
            String suffix = labels.isEmpty() ? "已更新。" : "已更新：" + String.join("、", labels) + "。";
            publish(task, actorId, EVENT_EDIT, "任务已更新",
                    summary -> summary + suffix, extra, updateEventKey(task, actorId, "edit"));
        });
    }

    /** 通知组装/发布全链路隔离：任何异常只记 warn，绝不向主业务传播。 */
    private void publishSafely(PmTask task, String eventType, Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            log.warn("[PM通知] 发布失败（不影响主业务）: eventType={}, taskId={}",
                    eventType, task != null ? task.getId() : null, e);
        }
    }

    private void publish(PmTask task, UUID actorId, String eventType, String title,
                         UnaryOperator<String> contentBuilder, Map<String, Object> extraPayload,
                         String eventKey) {
        List<UUID> recipients = recipientsOf(task, actorId);
        if (recipients.isEmpty()) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("taskId", task.getId().toString());
        if (task.getProjectId() != null) {
            payload.put("projectId", task.getProjectId().toString());
        }
        payload.put("event", eventType);
        if (extraPayload != null) {
            payload.putAll(extraPayload);
        }
        String taskTitle = textOrFallback(task.getTitle(), null, "任务");
        String summary = "任务「" + truncate(taskTitle, TASK_TITLE_SNIPPET_MAX) + "」";
        String content = truncate(contentBuilder.apply(summary), MAX_CONTENT_LENGTH);
        NotificationPublishCommand command = new NotificationPublishCommand(
                recipients,
                CATEGORY,
                eventType,
                truncate(title, MAX_TITLE_LENGTH),
                content,
                TARGET_TYPE_TASK,
                task.getId(),
                TARGET_URL_PREFIX + task.getId(),
                actorId,
                payload,
                eventKey,
                CHANNEL);
        notificationService.publish(command);
    }

    /** 接收人：执行人 + 报告人，去重并排除当前操作人。 */
    static List<UUID> recipientsOf(PmTask task, UUID actorId) {
        Set<UUID> recipients = new LinkedHashSet<>();
        if (task.getAssigneeId() != null) {
            recipients.add(task.getAssigneeId());
        }
        if (task.getReporterId() != null) {
            recipients.add(task.getReporterId());
        }
        if (actorId != null) {
            recipients.remove(actorId);
        }
        return new ArrayList<>(recipients);
    }

    /** 更新类事件幂等键：任务、写后版本与操作人共同界定一次业务写操作。 */
    static String updateEventKey(PmTask task, UUID actorId, String event) {
        long version = task.getVersion() == null ? 0L : task.getVersion();
        return EVENT_KEY_PREFIX + ":" + event + ":" + task.getId() + ":" + version + ":" + actorKey(actorId);
    }

    /** 评论类事件幂等键：评论不改变任务版本，使用评论活动 ID 区分多次评论。 */
    static String commentEventKey(PmTask task, UUID actorId, UUID activityId) {
        return EVENT_KEY_PREFIX + ":comment:" + task.getId() + ":" + activityId + ":" + actorKey(actorId);
    }

    private static String actorKey(UUID actorId) {
        return actorId == null ? "system" : actorId.toString();
    }

    private static String textOrFallback(String value, String fallback, String defaultValue) {
        if (value != null && !value.isBlank()) {
            return value.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return defaultValue;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        int end = maxLength - 1;
        if (end > 0 && Character.isHighSurrogate(trimmed.charAt(end - 1))) {
            end--;
        }
        return trimmed.substring(0, end) + "…";
    }
}
