package com.ruanzh.orm;

import com.mybatisflex.core.logicdelete.LogicDeleteProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 双字段逻辑删除处理器注册方式契约：{@code MyBatisFlexConfiguration} 必须用
 * {@code @Bean LogicDeleteProcessor} 声明（由 MyBatis-Flex starter 自动
 * {@code LogicDeleteManager.setProcessor(bean)}），不在构造器里手动 set 静态全局。
 *
 * <p>纯反射断言，不启动 Spring 容器（避免构造器里的方言/数据权限全局注册污染其它测试）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class DeleteTimeProcessorRegistrationTest {

    @Test
    void myBatisFlexConfiguration_declaresLogicDeleteProcessorBean() throws Exception {
        Method method = MyBatisFlexConfiguration.class.getDeclaredMethod("logicDeleteProcessor");
        assertEquals(LogicDeleteProcessor.class, method.getReturnType(),
                "@Bean 方法应返回 LogicDeleteProcessor（starter 的 ObjectProvider 类型）");
        assertTrue(method.isAnnotationPresent(Bean.class),
                "logicDeleteProcessor() 必须标注 @Bean（由 starter 的 ObjectProvider 自动注册）");
        // 不实例化配置类（构造器会注册方言/数据权限全局表）；仅校验 Bean 方法声明与注解。
        assertTrue(LogicDeleteProcessor.class.isAssignableFrom(method.getReturnType()),
                "返回类型应是 LogicDeleteProcessor 的实现");
    }
}
