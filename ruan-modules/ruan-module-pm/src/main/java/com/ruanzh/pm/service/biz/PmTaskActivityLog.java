package com.ruanzh.pm.service.biz;

import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 活动流写入器（{@code pm_task_activity} 只追加、禁止修改/删除；PM 技术设计 §4.7）。
 *
 * <p>每一次修改任务及其子数据（创建 / 普通更新 / 改状态 / 勾选标准 / 转派 / 附件挂载 / 删除）都写一条
 * {@code pm_task_activity}，{@code operation=edit|comment|attachment|system}；{@code metadata} 记 JSON：
 * edit 为 {@code [{field,from,to}]}（一次改多字段记多条），attachment 为 {@code {ownerType,ownerId,fileName}}。
 * 动作人取当前登录账户（actorId）与认证身份（actorType：web→user、API Key→agent；系统事件→system），
 * {@code sessionId}/{@code model} 原样落库用于回溯。</p>
 *
 * <p>本类只做「追加活动 + 元数据序列化」，业务端点（评论/改状态/…）在
 * {@code PmTaskActivityBizService}/{@code PmTaskBizService} 中编排；活动行只 INSERT，不提供 UPDATE/DELETE。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmTaskActivityLog {

    /** 独立的元数据 JSON 序列化器（与全局 ObjectMapper 配置解耦，保证 field/from/to 字段稳定）。 */
    private static final JsonMapper METADATA_MAPPER = JsonMapper.builder().build();

    private final PmTaskActivityService pmTaskActivityService;
    private final ProjectPermissionService projectPermissionService;

    /**
     * 追加一条活动（只追加；actor = 当前登录账户，actorType 由认证方式推导；系统事件可显式传 system）。
     *
     * @param taskId    所属任务
     * @param projectId 所属项目（冗余）
     * @param operation 操作类型：comment|attachment|edit|system
     * @param body      评论正文/变更描述（可空）
     * @param metadata  结构化载荷 JSON（可空）
     * @param sessionId AI 会话 ID（可空）
     * @param model     执行模型（可空）
     * @return 已保存的活动实体（含生成的活动 ID）
     */
    public PmTaskActivity append(UUID taskId, UUID projectId, String operation, String body,
                                 String metadata, String sessionId, String model) {
        UUID actorId = projectPermissionService.requireCurrentAccountId();
        return appendWithActor(sessionId, model, taskId, projectId, operation, body, metadata, actorId,
                currentActorType());
    }

    /**
     * 追加一条系统事件活动（{@code operation=system}，actorType=system；创建/删除等系统事件）。
     *
     * @param taskId    所属任务
     * @param projectId 所属项目
     * @param body      描述
     * @param metadata  结构化载荷 JSON（可空）
     * @return 已保存的活动实体
     */
    public PmTaskActivity appendSystem(UUID taskId, UUID projectId, String body, String metadata) {
        UUID actorId = projectPermissionService.requireCurrentAccountId();
        return appendWithActor(null, null, taskId, projectId, PmStatus.OP_SYSTEM, body, metadata, actorId,
                PmStatus.ACTOR_SYSTEM);
    }

    private PmTaskActivity appendWithActor(String sessionId, String model, UUID taskId, UUID projectId,
                                           String operation, String body, String metadata,
                                           UUID actorId, String actorType) {
        PmTaskActivity activity = new PmTaskActivity();
        activity.setProjectId(projectId);
        activity.setTaskId(taskId);
        activity.setOperation(operation);
        activity.setActorId(actorId);
        activity.setActorType(actorType);
        activity.setBody(body);
        activity.setMetadata(metadata);
        activity.setSessionId(sessionId);
        activity.setModel(model);
        pmTaskActivityService.save(activity);
        return activity;
    }

    /**
     * 当前请求的 actorType：API Key 认证 → {@code agent}；web 会话 → {@code user}。
     */
    public static String currentActorType() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null && snapshot.apiKey()) {
            return PmStatus.ACTOR_AGENT;
        }
        return PmStatus.ACTOR_USER;
    }

    /**
     * edit 活动的 metadata JSON：{@code [{"field":..,"from":..,"to":..}]}（一次改多字段记多条）。
     *
     * @param changes 字段变更列表
     * @return JSON 字符串
     */
    public static String editMetadata(List<FieldChange> changes) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if (changes != null) {
            for (FieldChange change : changes) {
                if (change == null) {
                    continue;
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("field", change.field());
                row.put("from", change.from());
                row.put("to", change.to());
                rows.add(row);
            }
        }
        return METADATA_MAPPER.writeValueAsString(rows);
    }

    /**
     * attachment 活动的 metadata JSON：{@code {ownerType,ownerId,fileName}}。
     *
     * @param ownerType 挂载对象类型：task|standard
     * @param ownerId   挂载对象 ID
     * @param fileName  文件名
     * @return JSON 字符串
     */
    public static String attachmentMetadata(String ownerType, UUID ownerId, String fileName) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("ownerType", ownerType);
        row.put("ownerId", ownerId == null ? null : ownerId.toString());
        row.put("fileName", fileName);
        return METADATA_MAPPER.writeValueAsString(row);
    }

    /**
     * 字段变更条目（{@code metadata} 的 {@code {field,from,to}}）：业务字段名 + 旧值/新值（字符串化，可空）。
     *
     * @param field 业务字段名（如 status/assigneeId/title）
     * @param from  旧值
     * @param to    新值
     */
    public record FieldChange(String field, String from, String to) {
    }

    /**
     * 活动实体 → VO（响应不暴露 deleted/delete_time）。
     *
     * @param entity 活动实体
     * @return VO（entity 为 null 返回 null）
     */
    public static PmTaskActivityVO toVo(PmTaskActivity entity, String actorName) {
        if (entity == null) {
            return null;
        }
        return new PmTaskActivityVO(entity.getId(), entity.getProjectId(), entity.getTaskId(),
                entity.getOperation(), entity.getActorId(), entity.getActorType(), entity.getBody(),
                entity.getMetadata(), entity.getSessionId(), entity.getModel(), entity.getCreated(),
                entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(), entity.getVersion(),
                actorName);
    }
}
