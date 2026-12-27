package com.ruanzh.message.service;

import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationPublishCommandTest {

    @Test
    void normalizesRecipientsChannelAndText() {
        UUID a = UUID.randomUUID();
        NotificationPublishCommand cmd = new NotificationPublishCommand(
                List.of(a, a), " pm ", "pm.task.assigned", " 任务指派 ", null,
                null, null, "/pm/task/1", null, Map.of("taskKey", "PM-1"), "key-1", null);
        assertEquals(1, cmd.recipients().size());
        assertEquals("pm", cmd.category());
        assertEquals("in_app", cmd.channel());
        assertEquals("任务指派", cmd.title());
        assertNull(cmd.content());
    }

    @Test
    void rejectsInvalidInputs() {
        UUID a = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(), "pm", "e.t", "t", null, null, null, null, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "", "e.t", "t", null, null, null, null, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "", null, null, null, null, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "x".repeat(33), "e.t", "t", null, null, null, null, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "t", null, null, null, "https://evil.com/a", null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "t", null, null, null, "//evil.com/a", null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "t", null, null, null, "/\\evil.com", null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "t", null, null, null, "/pm\n/redirect", null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(a), "pm", "e.t", "t", null, null, null, "/ok", null, null, null, "sms"));
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                IntStream.range(0, NotificationPublishCommand.MAX_RECIPIENTS + 1)
                        .mapToObj(i -> UUID.randomUUID()).toList(),
                "pm", "e.t", "t", null, null, null, null, null, null, null, null));
    }

    @Test
    void payloadIsCopiedImmutably() {
        Map<String, Object> mutable = new HashMap<>();
        mutable.put("k", "v");
        NotificationPublishCommand cmd = new NotificationPublishCommand(
                List.of(UUID.randomUUID()), "system", "system.test.ping", "测试", "内容",
                null, null, null, null, mutable, "ek", "in_app");
        mutable.put("k2", "v2");
        assertEquals(1, cmd.payload().size());
        assertThrows(UnsupportedOperationException.class, () -> cmd.payload().put("x", "y"));
    }

    @Test
    void payloadAllowsNullValuesButRejectsNullKeys() {
        Map<String, Object> withNullValue = new HashMap<>();
        withNullValue.put("reason", null);
        NotificationPublishCommand cmd = new NotificationPublishCommand(
                List.of(UUID.randomUUID()), "system", "system.test.ping", "测试", "内容",
                null, null, null, null, withNullValue, "ek", null);
        assertNull(cmd.payload().get("reason"));

        Map<String, Object> withNullKey = new HashMap<>();
        withNullKey.put(null, "v");
        assertThrows(IllegalArgumentException.class, () -> new NotificationPublishCommand(
                List.of(UUID.randomUUID()), "system", "system.test.ping", "测试", "内容",
                null, null, null, null, withNullKey, "ek", null));
    }
}
