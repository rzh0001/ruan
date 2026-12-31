package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 项目加入申请/邀请记录视图对象（{@code pm_project_member_manage}，响应不暴露 deleted/delete_time）。
 *
 * @param id            记录 ID（UUID v7）
 * @param projectId     所属项目
 * @param accountId     申请人或受邀人（sys_account.id）
 * @param type          类型：apply=申请加入 | invite=邀请加入
 * @param status        状态：pending|approved|rejected|expired
 * @param requestedBy   发起者：申请人自己 / 邀请人
 * @param handledBy     处理者：apply 由 admin/owner 审批 / invite 由被邀请人同意
 * @param handledAt     处理时间
 * @param targetRoleId  目标项目角色 sys_role.id（scope=project）
 * @param expiresAt     过期时间
 * @param message       申请理由/邀请附言
 * @param created       创建时间
 * @param createdBy     创建人
 * @param updated       更新时间
 * @param updatedBy     更新人
 * @param version       乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "项目加入申请/邀请记录视图对象")
public record PmProjectMemberManageVO(
        @Schema(description = "记录ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "申请人或受邀人") UUID accountId,
        @Schema(description = "类型：apply|invite") String type,
        @Schema(description = "状态：pending|approved|rejected|expired") String status,
        @Schema(description = "发起者") UUID requestedBy,
        @Schema(description = "处理者") UUID handledBy,
        @Schema(description = "处理时间") LocalDateTime handledAt,
        @Schema(description = "目标项目角色ID") UUID targetRoleId,
        @Schema(description = "过期时间") LocalDateTime expiresAt,
        @Schema(description = "申请理由/邀请附言") String message,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version,
        @Schema(description = "申请人/受邀人显示名（昵称优先）") String accountName,
        @Schema(description = "发起者显示名（昵称优先）") String requestedByName) {
}
