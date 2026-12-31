package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * 邀请候选人（账户简略信息，用于邀请加入项目时按姓名搜索选择）。
 *
 * <p>由 {@code GET /api/pm/project/{projectId}/invite-candidates} 返回；仅暴露账户 ID、展示名与登录名，
 * 不返回手机号、邮箱等敏感字段。</p>
 *
 * @param accountId   账户 ID
 * @param accountName 账户展示名（昵称优先，空则真实姓名、登录名）
 * @param loginName   登录账号
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "邀请候选人（账户简略信息）")
public record PmInviteCandidateVO(
        @Schema(description = "账户ID") UUID accountId,
        @Schema(description = "账户展示名（昵称优先，空则真实姓名、登录名）") String accountName,
        @Schema(description = "登录账号") String loginName) {
}
