package com.ruanzh;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * {@link MainApplication} 启动入口：main 必须把本类与命令行参数委托给 SpringApplication.run。
 */
class MainApplicationTest {

    @Test
    void main_delegatesToSpringApplicationRunWithThisClassAndArgs() {
        String[] args = {"--spring.profiles.active=test"};
        try (MockedStatic<SpringApplication> app = mockStatic(SpringApplication.class)) {
            ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
            app.when(() -> SpringApplication.run(MainApplication.class, args)).thenReturn(context);

            MainApplication.main(args);

            app.verify(() -> SpringApplication.run(MainApplication.class, args));
        }
    }
}
