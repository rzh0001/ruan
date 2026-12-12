package com.ruanzh.sys.annotation;

import com.ruanzh.annotation.OperationLog;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 操作日志注解元数据与默认值测试。
 */
class OperationLogAnnotationTest {

    @OperationLog
    void defaultValues() {
    }

    @OperationLog(module = "账号管理", action = "删除", description = "删除指定账号", recordParams = false)
    void customValues() {
    }

    @Test
    void shouldExposeRuntimeMethodAnnotationMetadata() {
        Retention annotation = OperationLog.class.getAnnotation(Retention.class);
        assertNotNull(annotation);
        assertEquals(RetentionPolicy.RUNTIME, annotation.value());

        Target target = OperationLog.class.getAnnotation(Target.class);
        assertNotNull(target);
        assertEquals(1, target.value().length);
        assertEquals(ElementType.METHOD, target.value()[0]);

        assertTrue(OperationLog.class.isAnnotationPresent(Documented.class));
    }

    @Test
    void shouldUseSensibleDefaults() throws Exception {
        OperationLog annotation = OperationLogAnnotationTest.class
                .getDeclaredMethod("defaultValues").getAnnotation(OperationLog.class);

        assertNotNull(annotation);
        assertEquals("", annotation.module());
        assertEquals("", annotation.action());
        assertEquals("", annotation.description());
        assertTrue(annotation.recordParams());
    }

    @Test
    void shouldReadCustomValues() throws Exception {
        OperationLog annotation = OperationLogAnnotationTest.class
                .getDeclaredMethod("customValues").getAnnotation(OperationLog.class);

        assertNotNull(annotation);
        assertEquals("账号管理", annotation.module());
        assertEquals("删除", annotation.action());
        assertEquals("删除指定账号", annotation.description());
        assertFalse(annotation.recordParams());
    }
}
