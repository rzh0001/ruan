package com.ruanzh.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 我的通知视图对象（不含 recipient_id，归属由服务端登录态保证）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "我的通知视图")
public record NotificationVO(
        @Schema(description = "主键ID") UUID id,
        @Schema(description = "通知通道") String channel,
        @Schema(description = "业务分类") String category,
        @Schema(description = "业务事件码") String eventType,
        @Schema(description = "通知标题") String title,
        @Schema(description = "通知摘要") String content,
        @Schema(description = "跳转对象类型") String targetType,
        @Schema(description = "跳转对象ID") UUID targetId,
        @Schema(description = "站内跳转地址") String targetUrl,
        @Schema(description = "触发人账户ID") UUID actorId,
        @Schema(description = "结构化上下文JSON") String payloadJson,
        @Schema(description = "阅读状态：0=未读，1=已读") Integer readStatus,
        @Schema(description = "阅读时间") LocalDateTime readAt,
        @Schema(description = "乐观锁版本号") Long version,
        @Schema(description = "创建时间") LocalDateTime created) {
}
