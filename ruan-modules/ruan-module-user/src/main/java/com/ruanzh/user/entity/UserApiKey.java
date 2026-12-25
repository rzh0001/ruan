package com.ruanzh.user.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.orm.UuidBinaryTypeHandler;
import com.ruanzh.user.base.UserOwnedEntity;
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
 * API Key 实体（表 sys_api_key，用户个人隐私域）。
 *
 * <p>一把 key 绑定一个 {@code sys_account.id}（{@code account_id} 列，继承自
 * {@link UserOwnedEntity} 并被 {@code UserScopeProvider} 强制过滤）与一组允许的三段式接口权限码
 * （{@code allowed_permission_codes}，JSON 数组）；key 为公开标识（{@code pk_...}），secret 仅创建时展示一次、
 * 库里只存 {@code secret_hash}（64 位小写 hex）。行不物理/逻辑删除：退役只靠 {@code revoked=1} /
 * {@code expires_at}，保留历史审计归属；key 字符串永不复用（唯一键 {@code uk_sys_api_key_key} 不含 delete_time）。</p>
 *
 * <p>旧 {@code scopes} 列由 V29 标为废弃：恒写 {@code []}，不复用、不解析、不参与判定。</p>
 *
 * <p><b>表名保留历史前缀 sys_</b>：V25 已发布迁移不改（owner 决策）；生命周期归用户个人域，
 * 由 {@code ruan-module-user} 承接（原 system 模块 → user 模块，表/列不变）。</p>
 *
 * <p>{@code deleted}/{@code delete_time} 由 {@code BaseEntity} 提供（deleted 为唯一逻辑删除列）。</p>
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
@Schema(description = "API Key（key+secret认证）")
@Table("sys_api_key")
public class UserApiKey extends UserOwnedEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键UUIDv7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** Key 名称/用途。 */
    @Schema(description = "Key名称/用途")
    private String name;

    /** 公开标识，如 pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}。 */
    @Schema(description = "公开标识 pk_...")
    @Column(value = "key")
    private String key;

    /** hex(SHA-256(secret))，64 位小写 hex，不存明文。 */
    @Schema(description = "secret 的 SHA-256 哈希", hidden = true)
    private String secretHash;

    /** 允许的三段式接口权限码数组（JSON 字符串），默认 []；空集表示不允许任何接口（fail-closed）。 */
    @Schema(description = "API Key 允许的三段式接口权限码 JSON 数组")
    private String allowedPermissionCodes;

    /** 【已废弃】旧技术白名单 scope JSON 数组，恒写 []，不复用/不解析/不参与判定。 */
    @Schema(description = "【已废弃】旧技术白名单 scope JSON 数组（恒写 []）")
    private String scopes;

    /** 最后使用时间（节流更新，>60s 才写库）。 */
    @Schema(description = "最后使用时间")
    private LocalDateTime lastUsedAt;

    /** 过期时间，NULL=永不过期。 */
    @Schema(description = "过期时间，NULL=永不过期")
    private LocalDateTime expiresAt;

    /** 是否吊销：0=正常，1=已吊销（业务状态，与 deleted 分工）。 */
    @Schema(description = "是否吊销：0=正常，1=已吊销")
    private Integer revoked;
}
