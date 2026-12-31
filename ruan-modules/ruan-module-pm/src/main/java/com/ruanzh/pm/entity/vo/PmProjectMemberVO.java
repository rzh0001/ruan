package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 项目成员视图对象（{@code pm_project_member}，响应不暴露 deleted/delete_time）。
 *
 * @param id        成员记录 ID（UUID v7）
 * @param projectId 所属项目
 * @param accountId 账户 ID（sys_account.id）
 * @param roleId    项目角色 ID（sys_role.id，scope=project）
 * @param roleCode  项目角色编码（project_owner / project_admin / project_member 或自定义项目角色编码）
 * @param joinedAt  加入时间
 * @param created   创建时间
 * @param createdBy 创建人
 * @param updated   更新时间
 * @param updatedBy 更新人
 * @param version   乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "项目成员视图对象")
public record PmProjectMemberVO(
        @Schema(description = "成员记录ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "账户ID") UUID accountId,
        @Schema(description = "项目角色ID") UUID roleId,
        @Schema(description = "项目角色编码") String roleCode,
        @Schema(description = "加入时间") LocalDateTime joinedAt,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version,
        @Schema(description = "成员显示名（昵称优先，空则真实姓名、登录名）") String accountName) {
}
