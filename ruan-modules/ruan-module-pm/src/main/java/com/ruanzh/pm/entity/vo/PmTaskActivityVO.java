package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 活动流视图对象（{@code pm_task_activity}，只追加；响应不暴露 deleted/delete_time）。
 *
 * @param id        活动 ID（UUID v7）
 * @param projectId 所属项目
 * @param taskId    所属任务
 * @param operation 操作类型：comment|attachment|edit|system
 * @param actorId   动作账户（sys_account.id，人或 agent）
 * @param actorType 动作身份类型：user|agent|system
 * @param body      评论正文/变更描述
 * @param metadata  结构化载荷 JSON 字符串（edit 记 [{field,from,to}]；attachment 记 {ownerType,ownerId,fileName}）
 * @param sessionId AI 会话 ID（可空）
 * @param model     执行所用模型（可空）
 * @param created   创建时间
 * @param createdBy 创建人
 * @param updated   更新时间
 * @param updatedBy 更新人
 * @param version   乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "活动流视图对象")
public record PmTaskActivityVO(
        @Schema(description = "活动ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "所属任务") UUID taskId,
        @Schema(description = "操作类型：comment|attachment|edit|system") String operation,
        @Schema(description = "动作账户") UUID actorId,
        @Schema(description = "动作身份类型：user|agent|system") String actorType,
        @Schema(description = "评论正文/变更描述") String body,
        @Schema(description = "结构化载荷JSON（edit: [{field,from,to}]；attachment: {ownerType,ownerId,fileName}）")
        String metadata,
        @Schema(description = "AI会话ID") String sessionId,
        @Schema(description = "执行所用模型") String model,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version,
        @Schema(description = "动作账户显示名（昵称优先，空则真实姓名、登录名）") String actorName) {
}
