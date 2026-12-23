package com.ruanzh.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 认证上下文（方案 C）：{@code AUTH_CONTEXT} 与内部查询标记独立、支持嵌套、finally 恢复、clear 清理、
 * 不跨线程/不随 propagate 传播（§2 认证上下文设计 + §6 用例 7/⑤）。
 */
class SystemContextAuthTest {

    @AfterEach
    void cleanup() {
        SystemContext.clear();
    }

    @Test
    void callAsAuthentication_marksContextAndReturnsValue() {
        assertFalse(SystemContext.isAuthentication());
        String result = SystemContext.callAsAuthentication(() -> {
            assertTrue(SystemContext.isAuthentication());
            assertFalse(SystemContext.isInternalQuery(), "认证上下文与内部查询标记独立");
            return "ok";
        });
        assertEquals("ok", result);
        assertFalse(SystemContext.isAuthentication(), "作用域结束必须清理 AUTH_CONTEXT");
    }

    @Test
    void runAsAuthentication_nestedAndExceptionRestores() {
        AtomicBoolean inner = new AtomicBoolean();
        SystemContext.runAsAuthentication(() -> {
            assertTrue(SystemContext.isAuthentication());
            // 嵌套：内层结束恢复外层为 true
            SystemContext.runAsAuthentication(() -> inner.set(SystemContext.isAuthentication()));
            assertTrue(inner.get());
            assertTrue(SystemContext.isAuthentication());
            // 嵌套抛异常：finally 恢复外层
            assertThrows(IllegalStateException.class, () -> SystemContext.runAsAuthentication(() -> {
                throw new IllegalStateException("boom");
            }));
            assertTrue(SystemContext.isAuthentication());
        });
        assertFalse(SystemContext.isAuthentication());

        // 最外层抛异常：必须清理（不残留 ThreadLocal）
        assertThrows(RuntimeException.class, () -> SystemContext.runAsAuthentication(() -> {
            throw new RuntimeException("fail");
        }));
        assertFalse(SystemContext.isAuthentication());
        assertFalse(SystemContext.isInternalQuery());
    }

    @Test
    void authContext_isIndependentFromInternalQuery_andPropagateDoesNotCarryIt() throws Exception {
        // 内部查询标记不置位 auth
        SystemContext.runAsInternal(() -> assertFalse(SystemContext.isAuthentication()));
        // 认证上下文不置位 internal
        SystemContext.runAsAuthentication(() -> assertFalse(SystemContext.isInternalQuery()));

        // propagate 不传播认证上下文（只传播 internal 标记）
        AtomicReference<Boolean> seen = new AtomicReference<>();
        AtomicReference<Runnable> box = new AtomicReference<>();
        SystemContext.runAsAuthentication(() -> box.set(SystemContext.propagate(() -> seen.set(SystemContext.isAuthentication()))));
        Thread t = new Thread(box.get());
        t.start();
        t.join();
        assertEquals(Boolean.FALSE, seen.get(), "认证上下文不得随 propagate 跨线程传播");

        // propagate 在 internal 下传播 internal
        AtomicReference<Boolean> seenInternal = new AtomicReference<>();
        AtomicReference<Runnable> boxInternal = new AtomicReference<>();
        SystemContext.runAsInternal(() -> boxInternal.set(SystemContext.propagate(
                () -> seenInternal.set(SystemContext.isInternalQuery()))));
        Thread t2 = new Thread(boxInternal.get());
        t2.start();
        t2.join();
        assertEquals(Boolean.TRUE, seenInternal.get(), "内部查询标记仍随 propagate 传播（保持原语义）");
        assertFalse(SystemContext.isAuthentication());
        assertFalse(SystemContext.isInternalQuery());
    }

    @Test
    void clear_removesAuthContextToo() {
        SystemContext.runAsAuthentication(() -> {
            assertTrue(SystemContext.isAuthentication());
            SystemContext.clear();
            assertFalse(SystemContext.isAuthentication(), "clear() 必须同步清理 AUTH_CONTEXT");
        });
        assertFalse(SystemContext.isAuthentication());
    }
}
