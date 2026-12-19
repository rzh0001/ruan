package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import io.minio.MinioClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * {@link MinioFileStorage} 客户端缓存的并发行为：
 * 命中路径无锁；同一配置并发未命中只构建一次（单 key 单飞）；不同配置互不阻塞（不存在全局锁）；
 * 缓存有界。
 */
class MinioFileStorageConcurrencyTest {

    private final ExecutorService pool = Executors.newFixedThreadPool(8);

    @AfterEach
    void tearDown() {
        pool.shutdownNow();
    }

    /** 可观测的测试子类：记录 createClient 次数，并允许对某个配置的构建过程加闸门。 */
    static class TestableStorage extends MinioFileStorage {
        final AtomicInteger createCount = new AtomicInteger();
        final java.util.concurrent.ConcurrentHashMap<String, CountDownLatch> gates =
                new java.util.concurrent.ConcurrentHashMap<>();

        @Override
        protected MinioClient createClient(SysFileConfig config) {
            createCount.incrementAndGet();
            CountDownLatch gate = gates.get(clientKey(config));
            if (gate != null) {
                try {
                    gate.await(); // 由测试 finally 释放，避免 gate 超时让旧全局锁实现"碰巧"也能通过
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            return mock(MinioClient.class);
        }
    }

    private static SysFileConfig config(String endpoint) {
        SysFileConfig config = new SysFileConfig();
        config.setEndpoint(endpoint);
        config.setAccessKey("ak");
        config.setSecretKey("sk");
        config.setRegion("us-east-1");
        config.setBucket("bucket");
        return config;
    }

    @Test
    void sameConfigConcurrentMisses_buildClientOnlyOnceAndShareInstance() throws Exception {
        TestableStorage storage = new TestableStorage();
        SysFileConfig config = config("http://minio-a:9000");

        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<MinioClient>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return storage.clientFor(config);
            }));
        }
        start.countDown();

        MinioClient first = futures.get(0).get(5, TimeUnit.SECONDS);
        for (Future<MinioClient> f : futures) {
            assertSame(first, f.get(5, TimeUnit.SECONDS), "同一配置必须返回同一客户端实例");
        }
        assertEquals(1, storage.createCount.get(), "同一配置并发未命中只允许构建一次（computeIfAbsent 单飞）");
    }

    @Test
    void differentConfigs_doNotBlockEachOtherOnCreationOrCacheHit() throws Exception {
        // 关键回归：旧实现用 synchronized(clientCache) 包住整个 clientFor（含 MinioClient 构建），
        // 配置 A 的构建被卡住时配置 B 的调用也必须能立即返回；否则说明仍存在全局串行锁。
        TestableStorage storage = new TestableStorage();
        SysFileConfig a = config("http://minio-a:9000");
        SysFileConfig b = config("http://minio-b:9000");

        CountDownLatch releaseA = new CountDownLatch(1);
        storage.gates.put(MinioFileStorage.clientKey(a), releaseA);
        Thread aThread = new Thread(() -> storage.clientFor(a), "minio-create-a");
        aThread.start();
        try {
            // 等 A 真正进入 createClient 并被闸门阻塞（createCount 在进入 gate 之前递增）
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (storage.createCount.get() < 1 && System.nanoTime() < deadline) {
                Thread.onSpinWait();
            }
            assertEquals(1, storage.createCount.get(), "A 应已进入 createClient 并被 gate 阻塞");

            // B 的调用必须在 A 仍阻塞时完成：若仍存在全局 synchronized 会一直阻塞直到超时
            MinioClient clientB = pool.submit(() -> storage.clientFor(b)).get(10, TimeUnit.SECONDS);
            assertTrue(clientB != null);
            assertTrue(storage.createCount.get() >= 2, "B 应独立构建客户端，不受 A 的构建阻塞");

            releaseA.countDown();
            aThread.join(5000);
            assertTrue(storage.createCount.get() >= 2);
            assertNotSame(storage.clientFor(a), clientB, "不同配置必须使用各自隔离的客户端");
        } finally {
            releaseA.countDown();
            aThread.interrupt();
            aThread.join(2000);
        }
    }

    @Test
    void cacheHit_doesNotRebuildClientAndIsLockFreeForReads() throws Exception {
        TestableStorage storage = new TestableStorage();
        SysFileConfig config = config("http://minio-hit:9000");

        MinioClient first = storage.clientFor(config);
        assertEquals(1, storage.createCount.get());

        // 缓存命中：多线程读取均复用同一实例且不再触发 createClient
        List<Future<MinioClient>> futures = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            futures.add(pool.submit(() -> storage.clientFor(config)));
        }
        for (Future<MinioClient> f : futures) {
            assertSame(first, f.get(5, TimeUnit.SECONDS));
        }
        assertEquals(1, storage.createCount.get(), "缓存命中不得再构建客户端");
    }

    @Test
    void clientCache_isBoundedByMaxCachedClients() {
        TestableStorage storage = new TestableStorage();
        for (int i = 0; i < 40; i++) {
            storage.clientFor(config("http://minio-" + i + ":9000"));
        }
        assertTrue(storage.cachedClientCount() <= 16,
                "客户端缓存必须有界（<=16），实际: " + storage.cachedClientCount());
        assertTrue(storage.cachedClientCount() > 0, "缓存不应被清空");
    }
}
