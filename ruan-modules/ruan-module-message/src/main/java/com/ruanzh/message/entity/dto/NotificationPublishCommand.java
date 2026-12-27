package com.ruanzh.message.entity.dto;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 站内通知发布命令（平台统一发布入口 {@code NotificationService.publish} 入参）。
 *
 * <p>调用方只提供业务字段与接收人集合，不直接操作 {@code sys_notification} 表；
 * 平台在业务事务 AFTER_COMMIT 后异步展开为「单人单条」落库。</p>
 *
 * @param recipients 接收账户 ID 集合（非空，去重）
 * @param category   顶层业务分类（必填，≤32 字符，如 system/pm/file/job/security）
 * @param eventType  业务事件码（必填，≤64 字符，约定 &lt;category&gt;.&lt;entity&gt;.&lt;action&gt;）
 * @param title      通知标题（必填，≤128 字符，禁止敏感信息）
 * @param content    通知摘要（可空，≤512 字符）
 * @param targetType 跳转对象类型（可空，≤32 字符）
 * @param targetId   跳转对象 ID（可空）
 * @param targetUrl  站内相对跳转路径（可空，必须以单个 / 开头，禁止 //、反斜杠、控制字符或带协议的外链）
 * @param actorId    触发人账户 ID（可空，系统事件为 null）
 * @param payload    最小结构化上下文（可空，禁止 secret/口令/敏感原文）
 * @param eventKey   幂等键（可空，≤128 字符；为空时平台生成随机 UUID 键，表示调用方不要求跨次幂等；传入同一 eventKey 对同一接收人去重）
 * @param channel    通知通道（可空，默认 in_app）
 * @author ruanzh
 * @since 1.0
 */
public record NotificationPublishCommand(
        Collection<UUID> recipients,
        String category,
        String eventType,
        String title,
        String content,
        String targetType,
        UUID targetId,
        String targetUrl,
        UUID actorId,
        Map<String, Object> payload,
        String eventKey,
        String channel) {

    /** 默认通道：站内通知。 */
    public static final String DEFAULT_CHANNEL = "in_app";

    /** 最大接收人数，防止单次发布无界扇出。 */
    public static final int MAX_RECIPIENTS = 1000;

    public NotificationPublishCommand {
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("接收人集合不能为空");
        }
        Set<UUID> distinct = new LinkedHashSet<>();
        for (UUID recipientId : recipients) {
            if (recipientId == null) {
                throw new IllegalArgumentException("接收人ID不能为null");
            }
            distinct.add(recipientId);
        }
        if (distinct.size() > MAX_RECIPIENTS) {
            throw new IllegalArgumentException("单次发布接收人数不能超过 " + MAX_RECIPIENTS);
        }
        recipients = java.util.List.copyOf(distinct);
        category = requireText(category, 32, "业务分类");
        eventType = requireText(eventType, 64, "事件码");
        title = requireText(title, 128, "通知标题");
        content = optionalText(content, 512, "通知摘要");
        targetType = optionalText(targetType, 32, "跳转对象类型");
        if (targetUrl != null && !targetUrl.isBlank()) {
            targetUrl = targetUrl.trim();
            if (!isSafeInternalTargetUrl(targetUrl) || targetUrl.length() > 256) {
                throw new IllegalArgumentException("跳转地址必须是长度不超过256的站内相对路径（以单个/开头，禁止//、反斜杠与控制字符）");
            }
        } else {
            targetUrl = null;
        }
        eventKey = optionalText(eventKey, 128, "幂等键");
        channel = (channel == null || channel.isBlank()) ? DEFAULT_CHANNEL : channel.trim();
        if (channel.length() > 16 || !DEFAULT_CHANNEL.equals(channel)) {
            throw new IllegalArgumentException("通知通道当前仅支持 in_app");
        }
        if (payload != null) {
            Map<String, Object> copy = new java.util.LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : payload.entrySet()) {
                if (entry.getKey() == null) {
                    throw new IllegalArgumentException("payload 的 key 不能为 null");
                }
                copy.put(entry.getKey(), entry.getValue());
            }
            payload = java.util.Collections.unmodifiableMap(copy);
        }
    }

    /** 与前端 {@code isSafeInternalTargetUrl} 完全一致的站内路径判定。 */
    public static boolean isSafeInternalTargetUrl(String value) {
        if (value == null || !value.startsWith("/") || value.startsWith("//") || value.contains("\\")) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static String requireText(String value, int maxLength, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(label + "长度不能超过 " + maxLength);
        }
        return trimmed;
    }

    private static String optionalText(String value, int maxLength, String label) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(label + "长度不能超过 " + maxLength);
        }
        return trimmed.isEmpty() ? null : trimmed;
    }
}
