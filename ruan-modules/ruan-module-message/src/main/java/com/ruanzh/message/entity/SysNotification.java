package com.ruanzh.message.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.orm.UuidBinaryTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 站内通知实体（表 {@code sys_notification}，单人单条）。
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
@Table("sys_notification")
public class SysNotification extends BaseEntity {

    /** 主键 UUIDv7。 */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 接收账户 ID（sys_account.id）。 */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID recipientId;

    /** 通知通道：in_app=站内通知。 */
    private String channel;

    /** 业务分类（system/pm/file/job/security 或调用方自定义）。 */
    private String category;

    /** 业务事件码（<category>.<entity>.<action>）。 */
    private String eventType;

    /** 通知标题（纯文本）。 */
    private String title;

    /** 通知摘要（纯文本）。 */
    private String content;

    /** 跳转对象类型（调用方定义）。 */
    private String targetType;

    /** 跳转对象 ID。 */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID targetId;

    /** 站内相对跳转路径（调用方生成）。 */
    private String targetUrl;

    /** 触发人账户 ID（系统事件为 null）。 */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID actorId;

    /** 最小结构化上下文 JSON。 */
    private String payloadJson;

    /** 幂等键。 */
    private String eventKey;

    /** 阅读状态：0=未读，1=已读。 */
    private Integer readStatus;

    /** 阅读时间。 */
    private LocalDateTime readAt;
}
