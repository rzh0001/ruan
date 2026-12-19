package com.ruanzh.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务执行器配置（替代 Spring Boot 默认的无界队列执行器）。
 *
 * <p>默认的 {@code applicationTaskExecutor}（Spring Boot 自动配置）使用 core=8 的平台线程池 +
 * 无界队列。审计日志（{@code SysOperationLogService.saveAsync}）、登录/注册/激活事件监听器
 * （{@code LoginEventListener} 等）都走 {@code @Async}：一旦 DB 变慢，无界队列会无限堆积任务，
 * 拖垮内存（OOM）。本配置改为有界线程池：</p>
 * <ul>
 *     <li>线程命名 {@code ruan-async-}：日志/线程 dump 可区分业务线程池；</li>
 *     <li>有界队列 {@code queueCapacity=200}：队列满时由 {@link ThreadPoolExecutor.CallerRunsPolicy}
 *         在提交线程执行任务（背压），不静默丢弃审计/登录事件；</li>
 *     <li>关闭时等待在途任务完成（最多 30 秒），避免应用退出时丢日志。</li>
 * </ul>
 *
 * <p><b>关于虚拟线程：</b>当前<u>不启用</u> {@code spring.threads.virtual.enabled}。批次4 已移除
 * {@code MinioFileStorage} 的全局 {@code synchronized} 缓存锁（改用 {@code ConcurrentHashMap}），
 * 但虚拟线程 pinning 风险主要来自第三方库在 {@code synchronized} 块内做阻塞 I/O：MySQL JDBC 驱动
 * （连接/查询的 socket 读）、Lettuce/Redis 客户端、Sa-Token/Quartz 等；{@code RuntimeLogServiceImpl}
 * 仅剩内存缓冲写（非阻塞）的 {@code synchronized}。当前 Tomcat 200 平台线程已与 prod Hikari 50 连接池匹配，
 * 未做 pinning/吞吐压测前不宜全局开启；待对上述依赖专项压测后再评估。有界平台线程池已能消除无界队列 OOM 风险。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class AsyncConfig {

    /** 与 Spring Boot 约定的默认执行器 Bean 名，命名一致才会被 @Async 自动采用并替换自动配置。 */
    public static final String APPLICATION_TASK_EXECUTOR_BEAN_NAME = "applicationTaskExecutor";

    public static final int CORE_POOL_SIZE = 4;
    public static final int MAX_POOL_SIZE = 16;
    public static final int QUEUE_CAPACITY = 200;
    public static final int KEEP_ALIVE_SECONDS = 60;
    public static final String THREAD_NAME_PREFIX = "ruan-async-";

    @Bean(name = APPLICATION_TASK_EXECUTOR_BEAN_NAME)
    public ThreadPoolTaskExecutor applicationTaskExecutor() {
        return newExecutor(CORE_POOL_SIZE, MAX_POOL_SIZE, QUEUE_CAPACITY, THREAD_NAME_PREFIX);
    }

    /** 构造有界执行器（包级可见便于测试用小参数验证拒绝策略）。 */
    static ThreadPoolTaskExecutor newExecutor(int corePoolSize, int maxPoolSize, int queueCapacity,
                                              String threadNamePrefix) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        executor.setThreadNamePrefix(threadNamePrefix);
        // 队列满时由提交线程自己执行（背压），绝不静默丢弃审计/登录事件
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }
}
