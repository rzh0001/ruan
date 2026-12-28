package com.ruanzh.sys.service.biz;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ProdConfigurationGuard}：prod profile 必填环境变量缺失时 fail-fast。
 */
class ProdConfigurationGuardTest {

    @Test
    void guardOnlyActiveInProdProfile() {
        Profile profile = ProdConfigurationGuard.class.getAnnotation(Profile.class);
        assertNotNull(profile);
        assertEquals(1, profile.value().length);
        assertEquals("prod", profile.value()[0]);
    }

    @Test
    void missingRequiredConfigFailsFastWithClearEnvNames() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:mysql://prod-host:3306/ruan");
        env.setProperty("app.frontend-url", "https://admin.example.com");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new ProdConfigurationGuard(env).run(null));
        assertTrue(error.getMessage().contains("DB_PASSWORD"), error.getMessage());
        assertTrue(error.getMessage().contains("BOOTSTRAP_ADMIN_PASSWORD"), error.getMessage());
        assertTrue(error.getMessage().contains("MAIL_HOST"), error.getMessage());
    }

    @Test
    void allRequiredConfigPresentStartsNormally() {
        MockEnvironment env = new MockEnvironment();
        for (String key : List.of("spring.datasource.url", "spring.datasource.password",
                "spring.data.redis.host", "spring.data.redis.password", "spring.mail.host",
                "spring.mail.username", "spring.mail.password", "app.host", "app.frontend-url",
                "app.bootstrap-admin.password")) {
            env.setProperty(key, "configured");
        }
        assertDoesNotThrow(() -> new ProdConfigurationGuard(env).run(null));
    }
}
