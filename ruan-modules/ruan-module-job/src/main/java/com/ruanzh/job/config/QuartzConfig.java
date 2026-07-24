package com.ruanzh.job.config;

import lombok.RequiredArgsConstructor;
import org.quartz.Scheduler;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.quartz.autoconfigure.QuartzProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * 手动 Quartz 调度器配置
 * <p>
 * 替代 Spring Boot 4.1.0 的 QuartzAutoConfiguration（因该配置引用了已移除的
 * {@code DatabaseInitializationDependencyConfigurer} 类导致启动失败）。
 * 配置内容与 spring.quartz.* 属性完全对应。
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
@EnableConfigurationProperties(QuartzProperties.class)
@RequiredArgsConstructor
public class QuartzConfig {

    private final QuartzProperties quartzProperties;
    private final DataSource dataSource;
    private final PlatformTransactionManager transactionManager;

    /**
     * 创建 SchedulerFactoryBean，完全替代 QuartzAutoConfiguration 的逻辑
     * <p>
     * SchedulerFactoryBean 内置 Spring 感知的 AdaptableJobFactory，
     * 不需要额外配置自定义 JobFactory。
     */
    @Bean
    @DependsOn("flyway")
    public SchedulerFactoryBean quartzScheduler() {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();

        // 数据源 & 事务管理器（对应 job-store-type: jdbc）
        factory.setDataSource(dataSource);
        factory.setTransactionManager(transactionManager);

        // 从 spring.quartz.properties 构建 Quartz 原生配置
        Properties properties = new Properties();
        properties.putAll(quartzProperties.getProperties());
        factory.setQuartzProperties(properties);

        // 基本设置
        factory.setSchedulerName(quartzProperties.getSchedulerName());
        factory.setOverwriteExistingJobs(quartzProperties.isOverwriteExistingJobs());
        factory.setAutoStartup(quartzProperties.isAutoStartup());
        factory.setStartupDelay((int) quartzProperties.getStartupDelay().getSeconds());

        return factory;
    }

    /**
     * 暴露 Scheduler Bean，供 JobInfoServiceImpl 注入
     */
    @Bean
    public Scheduler scheduler(SchedulerFactoryBean factory) {
        return factory.getScheduler();
    }
}
