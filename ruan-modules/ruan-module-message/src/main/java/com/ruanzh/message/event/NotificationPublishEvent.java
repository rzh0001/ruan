package com.ruanzh.message.event;

import com.ruanzh.message.entity.dto.NotificationPublishCommand;

/**
 * 站内通知投递事件（在业务事务内发布，事务提交后由监听器异步消费）。
 *
 * @param command    原始发布命令
 * @param resolvedEventKey 已解析的幂等键（调用方未传时由平台生成的 UUID）
 * @param traceId    业务线程 traceId（用于异步线程日志串联）
 * @author ruanzh
 * @since 1.0
 */
public record NotificationPublishEvent(NotificationPublishCommand command, String resolvedEventKey, String traceId) {
}
