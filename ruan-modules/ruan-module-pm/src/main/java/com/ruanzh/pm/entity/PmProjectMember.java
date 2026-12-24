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
 * 项目成员实体（表 {@code pm_project_member}，当前有效成员，一人一条）。
 *
 * <p>{@code role_id} 指向 {@code sys_role.id}（且 {@code scope=project}：project_owner /
 * project_admin / project_member 或自定义项目角色），不存字符串枚举；唯一键
 * {@code (project_id, account_id, delete_time)}。</p>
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
@Schema(description = "项目成员（当前有效）")
@Table("pm_project_member")
public class PmProjectMember extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 所属项目。 */
    @Schema(description = "所属项目")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID projectId;

    /** sys_account.id（人或 agent）。 */
    @Schema(description = "账户ID（sys_account.id）")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    /** 项目角色：sys_role.id，且 scope=project。 */
    @Schema(description = "项目角色：sys_role.id（scope=project）")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID roleId;

    /** 加入时间。 */
    @Schema(description = "加入时间")
    private LocalDateTime joinedAt;
}
