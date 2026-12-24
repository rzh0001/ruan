package com.ruanzh.pm.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 加入申请/邀请记录实体（表 {@code pm_project_member_manage}，每次事件一条，可追溯多次）。
 *
 * <p>{@code type=apply|invite}；{@code status=pending|approved|rejected|expired}；
 * 同一 account+project 只允许一条 pending（业务层控制）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "项目加入申请/邀请记录")
@Table("pm_project_member_manage")
public class PmProjectMemberManage extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** 申请人或受邀人（sys_account.id）。 */
    @Schema(description = "申请人或受邀人")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    /** 类型：apply=申请加入|invite=邀请加入。 */
    @Schema(description = "类型：apply|invite")
    private String type;

    /** 审批状态：pending|approved|rejected|expired。 */
    @Schema(description = "审批状态：pending|approved|rejected|expired")
    private String status;

    /** 发起者：申请人自己 / 邀请人。 */
    @Schema(description = "发起者")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID requestedBy;

    /** 处理者：apply 由 admin 审 / invite 由被邀请人同意。 */
    @Schema(description = "处理者")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID handledBy;

    /** 处理时间。 */
    @Schema(description = "处理时间")
    private LocalDateTime handledAt;

    /** 目标项目角色 sys_role.id(scope=project)。 */
    @Schema(description = "目标项目角色")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID targetRoleId;

    /** 邀请/申请过期时间。 */
    @Schema(description = "过期时间")
    private LocalDateTime expiresAt;

    /** 申请理由/邀请附言。 */
    @Schema(description = "申请理由/邀请附言")
    private String message;
}
