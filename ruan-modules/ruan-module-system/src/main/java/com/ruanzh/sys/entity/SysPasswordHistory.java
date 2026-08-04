package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 账户密码历史表 实体
 *
 * 记录每个账户最近使用的密码哈希（BCrypt），
 * 用于禁止短时间重复使用最近 N 次密码（security.password.history.count）。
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
@Schema(description = "账户密码历史表")
@Table("sys_password_history")
public class SysPasswordHistory extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 账户ID
     */
    @Schema(description = "账户ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    /**
     * 历史密码（BCrypt 哈希，不存明文）
     */
    @Schema(description = "历史密码哈希")
    private String password;

}