package com.ruanzh.sys.service.biz;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PlatformConfigurationGuard}：platform profile 必填配置缺失时 fail-fast。
 */
class PlatformConfigurationGuardTest {

    private static final String[] REQUIRED = {
            "spring.datasource.url",
            "spring.datasource.password",
            "spring.data.redis.host",
            "spring.data.redis.password",
            "app.bootstrap-admin.password",
    };

    @Test
    void guardOnlyActiveInPlatformProfile() {
        Profile profile = PlatformConfigurationGuard.class.getAnnotation(Profile.class);
        assertNotNull(profile);
        assertEquals(1, profile.value().length);
        assertEquals("platform", profile.value()[0]);
    }

    @Test
    void missingRequiredConfigFailsFast() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:mysql://127.0.0.1:3306/ruan_test_applayout");
        env.setProperty("spring.datasource.password", "secret");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new PlatformConfigurationGuard(env).run(null));
        assertTrue(error.getMessage().contains("spring.data.redis.host"), error.getMessage());
        assertTrue(error.getMessage().contains("BOOTSTRAP_ADMIN_PASSWORD"), error.getMessage());
    }

    @Test
    void allRequiredConfigPresentStartsNormally() {
        MockEnvironment env = new MockEnvironment();
        for (String key : REQUIRED) {
            env.setProperty(key, "configured");
        }
        assertDoesNotThrow(() -> new PlatformConfigurationGuard(env).run(null));
    }
}
