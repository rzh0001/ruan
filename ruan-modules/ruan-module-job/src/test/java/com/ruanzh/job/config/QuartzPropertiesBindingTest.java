package com.ruanzh.job.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindResult;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.quartz.autoconfigure.JobStoreType;
import org.springframework.boot.quartz.autoconfigure.QuartzProperties;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 application.yml 的 spring.quartz.* 能被 QuartzProperties 真正绑定，
 * 且原 spring.scheduler.* 死配置已移除、prod 不再重复定义冲突块。
 *
 * @author ruanzh
 * @since 1.0
 */
class QuartzPropertiesBindingTest {

    @Test
    void springQuartzPropertiesBindToQuartzProperties() throws IOException {
        StandardEnvironment env = applicationEnvironment("application.yml");

        BindResult<QuartzProperties> result = Binder.get(env).bind("spring.quartz", QuartzProperties.class);
        assertTrue(result.isBound());

        QuartzProperties properties = result.get();
        assertEquals(JobStoreType.JDBC, properties.getJobStoreType());
        assertEquals("RuanScheduler", properties.getSchedulerName());
        assertEquals(Duration.ofSeconds(1), properties.getStartupDelay());
        assertTrue(properties.isAutoStartup());
        assertTrue(properties.isOverwriteExistingJobs());

        assertEquals("true", properties.getProperties().get("org.quartz.jobStore.isClustered"));
        assertEquals("true", properties.getProperties().get("org.quartz.jobStore.txIsolationLevelReadCommitted"));
        assertNull(properties.getProperties().get("org.quartz.jobStore.txIsolationLevelSerializable"));
        assertEquals("20", properties.getProperties().get("org.quartz.threadPool.threadCount"));
        assertEquals("1", properties.getProperties().get("org.quartz.jobStore.maxMisfiresToHandleAtATime"));
    }

    @Test
    void deadSchedulerPrefixAndProdQuartzBlockAreRemoved() throws IOException {
        StandardEnvironment env = applicationEnvironment("application.yml");
        assertNull(env.getProperty("spring.scheduler.job-store-type"));
        assertNull(env.getProperty("spring.scheduler.scheduler-name"));

        // prod 只保留必要的环境差异，不再重复定义 spring.quartz 造成冲突
        StandardEnvironment prod = applicationEnvironment("application-prod.yml");
        assertNull(prod.getProperty("spring.quartz.job-store-type"));
        assertNull(prod.getProperty("spring.quartz.properties.org.quartz.jobStore.isClustered"));
    }

    private static StandardEnvironment applicationEnvironment(String name) throws IOException {
        List<org.springframework.core.env.PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load(name, new FileSystemResource(locate(name)));
        assertEquals(1, sources.size());
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(sources.get(0));
        return env;
    }

    /** 配置文件在 ruan-starter 模块，测试可能从仓库根或任一模块目录启动。 */
    private static Path locate(String name) {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 5 && dir != null; i++) {
            Path candidate = dir.resolve("ruan-starter/src/main/resources").resolve(name);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未找到配置文件: " + name);
    }
}
