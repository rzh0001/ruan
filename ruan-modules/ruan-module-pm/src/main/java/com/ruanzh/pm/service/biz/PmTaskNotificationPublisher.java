package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.entity.PmProject;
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

import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;

/**
 * PM 任务业务通知发布器：在任务写操作事务内组装 {@link NotificationPublishCommand}，
 * 统一交给通知中心平台 {@link NotificationService#publish(NotificationPublishCommand)}，
 * 由平台在 AFTER_COMMIT 后异步幂等落库。
 *
 * <p><b>接收人</b>：任务执行人（assigneeId）+ 报告人（reporterId），去重并排除当前操作人 actorId；
 * 无接收人时不发布。指派/转派使用新执行人快照，同样排除操作人自己。</p>
 *
 * <p><b>幂等键</b>：{@code <eventType>:<activityId>}，同一业务动作只投递一次；活动 ID 缺失时回退
 * {@code <eventType>:<taskId>:<version>}。通知失败只记 warn，不向主业务抛异常。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmTaskNotificationPublisher {

    /** 通知分类：PM 任务。 */
    public static final String CATEGORY = "pm";
    /** 事件：指派/转派。 */
    public static final String EVENT_ASSIGNED = "pm.task.assigned";
    /** 事件：评论。 */
    public static final String EVENT_COMMENTED = "pm.task.commented";
    /** 事件：状态变更。 */
    public static final String EVENT_STATUS_CHANGED = "pm.task.status_changed";
    /** 事件：普通编辑。 */
    public static final String EVENT_EDITED = "pm.task.edited";
    /** 跳转对象类型：任务。 */
    public static final String TARGET_TYPE_TASK = "task";
    /** 站内详情页路径前缀（当前旧 PM 前端尚无该路由，由 PM 模块版本一起实现）。 */
    public static final String TARGET_URL_PREFIX = "/pm/task/";
    /** 通知通道：站内。 */
    public static final String CHANNEL_IN_APP = "in_app";

    private static final int MAX_TITLE_LENGTH = 128;
    private static final int MAX_CONTENT_LENGTH = 512;
    private static final int TASK_TITLE_SNIPPET_MAX = 80;

    private static final Map<String, String> FIELD_LABELS = Map.ofEntries(
            Map.entry("title", "标题"),
            Map.entry("description", "描述"),
            Map.entry("type", "类型"),
            Map.entry("priority", "优先级"),
            Map.entry("status", "状态"),
            Map.entry("assigneeId", "执行人"),
            Map.entry("parentId", "父任务"),
            Map.entry("planId", "所属计划"),
            Map.entry("estimate", "估点"));

    private final NotificationService notificationService;
    private final PmProjectMapper pmProjectMapper;

    /**
     * 发布指派/转派通知（接收人=新执行人+报告人，排除操作人）。
     *
     * @param task       任务快照（assigneeId 为新执行人）
     * @param actorId    当前操作人
     * @param activityId 对应活动 ID（幂等键组成部分，可空）
     */
    public void publishAssigned(PmTask task, UUID actorId, UUID activityId) {
        publish(task, actorId, EVENT_ASSIGNED, "任务指派通知",
                summary -> summary + "执行人已更新。", activityId, null);
    }

    /**
     * 发布评论通知（接收人=执行人+报告人，排除评论人）。
     *
     * @param task       任务快照
     * @param actorId    当前评论人
     * @param activityId 评论活动 ID（幂等键组成部分，可空）
     */
    public void publishCommented(PmTask task, UUID actorId, UUID activityId) {
        publish(task, actorId, EVENT_COMMENTED, "任务有新评论",
                summary -> summary + "有新评论，请查看任务详情。", activityId, null);
    }

    /**
     * 发布状态变更通知（接收人=执行人+报告人，排除操作人）。
     *
     * @param task          任务快照（status 为新状态）
     * @param actorId       当前操作人
     * @param activityId    状态变更活动 ID（幂等键组成部分，可空）
     * @param fromStatusLabel 旧状态显示名（可空，回退 code）
     * @param toStatusLabel   新状态显示名（可空，回退 code）
     * @param fromStatus    旧状态 code
     * @param toStatus      新状态 code
     */
    public void publishStatusChanged(PmTask task, UUID actorId, UUID activityId,
                                     String fromStatusLabel, String toStatusLabel,
                                     String fromStatus, String toStatus) {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("fromStatus", fromStatus);
        extra.put("toStatus", toStatus);
        String fromLabel = labelOrFallback(fromStatusLabel, fromStatus);
        String toLabel = labelOrFallback(toStatusLabel, toStatus);
        publish(task, actorId, EVENT_STATUS_CHANGED, "任务状态已变更",
                summary -> summary + "状态由「" + fromLabel + "」变更为「" + toLabel + "」。",
                activityId, extra);
    }

    /**
     * 发布普通编辑通知（接收人=执行人+报告人，排除操作人）。
     *
     * @param task             任务快照
     * @param actorId          当前操作人
     * @param activityId       编辑活动 ID（幂等键组成部分，可空）
     * @param changedFieldCodes 变更字段 code 列表（不含纯指派/纯状态）
     */
    public void publishEdited(PmTask task, UUID actorId, UUID activityId, List<String> changedFieldCodes) {
        List<String> fields = changedFieldCodes == null ? List.of() : List.copyOf(changedFieldCodes);
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("changedFields", fields);
        List<String> labels = new ArrayList<>();
        for (String field : fields) {
            if (field != null && !field.isBlank()) {
                labels.add(FIELD_LABELS.getOrDefault(field, field));
            }
        }
        String suffix = labels.isEmpty() ? "已更新。" : "已更新：" + String.join("、", labels) + "。";
        publish(task, actorId, EVENT_EDITED, "任务内容已更新",
                summary -> summary + suffix, activityId, extra);
    }

    /**
     * 统一发布入口：接收人计算、文案组装、站内路径与幂等键生成均在服务端完成；
     * 任何异常只记 warn，不影响主业务事务。
     */
    private void publish(PmTask task, UUID actorId, String eventType, String title,
                         UnaryOperator<String> contentBuilder, UUID activityId,
                         Map<String, Object> extraPayload) {
        if (task == null || task.getId() == null) {
            return;
        }
        List<UUID> recipients = recipientsOf(task, actorId);
        if (recipients.isEmpty()) {
            return;
        }
        try {
            String projectKey = resolveProjectKey(task.getProjectId());
            String taskKey = formatTaskKey(projectKey, task);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("taskId", task.getId().toString());
            payload.put("taskKey", taskKey);
            if (projectKey != null && !projectKey.isBlank()) {
                payload.put("projectKey", projectKey);
            }
            if (extraPayload != null) {
                payload.putAll(extraPayload);
            }
            String summary = "任务 " + taskKey + "「" + truncate(task.getTitle(), TASK_TITLE_SNIPPET_MAX) + "」";
            String content = contentBuilder.apply(summary);
            NotificationPublishCommand command = new NotificationPublishCommand(
                    recipients,
                    CATEGORY,
                    eventType,
                    truncate(title, MAX_TITLE_LENGTH),
                    truncate(content, MAX_CONTENT_LENGTH),
                    TARGET_TYPE_TASK,
                    task.getId(),
                    TARGET_URL_PREFIX + task.getId(),
                    actorId,
                    payload,
                    eventKey(eventType, activityId, task),
                    CHANNEL_IN_APP);
            notificationService.publish(command);
        } catch (Exception e) {
            log.warn("[PM通知] 发布失败（不影响主业务）: eventType={}, taskId={}", eventType, task.getId(), e);
        }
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

    /** 幂等键：优先 activityId，缺失时回退 taskId + version。 */
    static String eventKey(String eventType, UUID activityId, PmTask task) {
        if (activityId != null) {
            return eventType + ":" + activityId;
        }
        long version = task.getVersion() == null ? 0L : task.getVersion();
        return eventType + ":" + task.getId() + ":" + version;
    }

    private String resolveProjectKey(UUID projectId) {
        if (projectId == null) {
            return null;
        }
        PmProject project = pmProjectMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.eq(projectId)));
        return project == null ? null : project.getKey();
    }

    private static String formatTaskKey(String projectKey, PmTask task) {
        String numPart = task.getNum() == null
                ? task.getId().toString().substring(0, 8) : String.valueOf(task.getNum());
        if (projectKey == null || projectKey.isBlank()) {
            return "#" + numPart;
        }
        return projectKey + "-" + numPart;
    }

    private static String labelOrFallback(String label, String code) {
        if (label != null && !label.isBlank()) {
            return label;
        }
        return code == null ? "未知状态" : code;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        // 与平台 NotificationPublishCommand 的 String.length() 上限口径一致，并避免截断代理对
        int end = maxLength - 1;
        if (end > 0 && Character.isHighSurrogate(trimmed.charAt(end - 1))) {
            end--;
        }
        return trimmed.substring(0, end) + "…";
    }
}
