package com.ruanzh.web.config;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link AsyncConfig} 有界执行器：线程命名、有界队列、CallerRuns 拒绝策略（背压不丢任务）。
 */
class AsyncConfigTest {

    @Test
    void beanExecutor_isBoundedWithNamedThreadsAndCallerRunsPolicy() {
        AsyncConfig config = new AsyncConfig();
        ThreadPoolTaskExecutor executor = config.applicationTaskExecutor();
        executor.initialize();
        try {
            assertEquals(AsyncConfig.CORE_POOL_SIZE, executor.getCorePoolSize());
            assertEquals(AsyncConfig.MAX_POOL_SIZE, executor.getMaxPoolSize());
            assertEquals(AsyncConfig.QUEUE_CAPACITY, executor.getQueueCapacity());
            assertEquals(AsyncConfig.THREAD_NAME_PREFIX, executor.getThreadNamePrefix());
            assertTrue(executor.getThreadPoolExecutor().getRejectedExecutionHandler()
                            instanceof java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy,
                    "队列满时必须走 CallerRunsPolicy 背压，不能静默丢弃审计/登录事件");
            assertTrue(executor.getThreadPoolExecutor().getQueue().remainingCapacity() == AsyncConfig.QUEUE_CAPACITY,
                    "队列必须有界（默认无界队列会堆积 OOM）");
            assertEquals("ruan-async-", executor.getThreadNamePrefix());
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void saturatedExecutor_runsExtraTaskOnCallerThreadInsteadOfDropping() throws Exception {
        // 小参数复现拒绝路径：1 个核心线程 + 1 个队列位
        ThreadPoolTaskExecutor executor = AsyncConfig.newExecutor(1, 1, 1, "test-async-");
        executor.initialize();
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch running = new CountDownLatch(1);
        try {
            // 1) 占满唯一线程
            executor.execute(() -> {
                running.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            assertTrue(running.await(5, TimeUnit.SECONDS), "核心线程应已开始执行");
            // 2) 占满唯一队列位
            executor.execute(() -> {
            });

            // 3) 第 3 个任务触发拒绝策略：CallerRunsPolicy 在提交线程（当前 main 线程）执行，不丢弃
            AtomicReference<String> executedOn = new AtomicReference<>();
            AtomicBoolean ran = new AtomicBoolean(false);
            executor.execute(() -> {
                executedOn.set(Thread.currentThread().getName());
                ran.set(true);
            });
            assertTrue(ran.get(), "被拒绝的任务必须仍然执行（CallerRuns），不得被丢弃");
            assertEquals(Thread.currentThread().getName(), executedOn.get(),
                    "CallerRunsPolicy 应在提交线程执行");
        } finally {
            release.countDown();
            executor.shutdown();
        }
    }

    @Test
    void beanExecutor_threadsUseConfiguredNamePrefix() throws Exception {
        ThreadPoolTaskExecutor executor = AsyncConfig.newExecutor(1, 1, 1, "ruan-async-");
        executor.initialize();
        try {
            AtomicReference<String> threadName = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            executor.execute(() -> {
                threadName.set(Thread.currentThread().getName());
                done.countDown();
            });
            assertTrue(done.await(5, TimeUnit.SECONDS));
            assertNotNull(threadName.get());
            assertTrue(threadName.get().startsWith("ruan-async-"), "线程名便于日志/线程 dump 区分: " + threadName.get());
        } finally {
            executor.shutdown();
        }
    }
}
