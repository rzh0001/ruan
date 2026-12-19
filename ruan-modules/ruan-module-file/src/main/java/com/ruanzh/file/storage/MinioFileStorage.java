package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import io.minio.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 文件存储（S3 兼容）。
 *
 * <p>必须注册为 Spring Bean（{@code @Component}）：{@code FileServiceImpl}/{@code FileOrchestrationService}
 * 按 {@code List<FileStorage>} 收集各存储实现并按 {@link FileStorage#storageType()} 建立路由；
 * 缺失注册时 {@code sys_file_config.storage_type=minio} 会在运行时抛「不支持的存储类型」。</p>
 */
@Component
public class MinioFileStorage implements FileStorage {

    private static final Logger log = LoggerFactory.getLogger(MinioFileStorage.class);

    /** 客户端缓存上限：真实存储配置远少于此值；超出后近似淘汰任意非当前配置的客户端。 */
    private static final int MAX_CACHED_CLIENTS = 16;

    /**
     * 按存储配置指纹缓存客户端（有界，近似淘汰）。
     * 旧实现用单个 minioClient + 双重检查锁，第一次调用就把客户端绑定到首个配置的
     * endpoint/凭据；当存在多套存储配置时会用错误的凭据访问错误的桶（越权/串数据）。
     * 这里改为按配置指纹隔离客户端。
     *
     * <p><b>并发：</b>不再使用全局 {@code synchronized(clientCache)}（缓存命中读也要抢锁，
     * 所有文件操作全局串行，虚拟线程下还会 pin 载体线程）。改用 {@link ConcurrentHashMap}：
     * 命中路径 {@code get} 无锁；未命中用 {@code computeIfAbsent} 只对单个 key 的哈希桶加锁，
     * 临界区内仅构建并写入客户端对象（纯本地构建，无网络 I/O）；upload/download/stat/presign
     * 等网络调用全部在锁外执行，不同 key 可并行。</p>
     */
    private final ConcurrentHashMap<String, MinioClient> clientCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        log.info("MinIO 文件存储初始化完成");
    }

    /**
     * 获取（或创建）配置对应的 MinIO 客户端。
     * 同一配置并发未命中时 {@code computeIfAbsent} 保证只构建一次（单 key 单飞）。
     */
    MinioClient clientFor(SysFileConfig config) {
        String key = clientKey(config);
        MinioClient cached = clientCache.get(key);
        if (cached != null) {
            return cached;
        }
        MinioClient client = clientCache.computeIfAbsent(key, k -> createClient(config));
        evictIfOverLimit(key);
        return client;
    }

    /** 配置指纹：endpoint|accessKey|secretKey|region。 */
    static String clientKey(SysFileConfig config) {
        return String.valueOf(config.getEndpoint()) + '|'
                + String.valueOf(config.getAccessKey()) + '|'
                + String.valueOf(config.getSecretKey()) + '|'
                + String.valueOf(config.getRegion());
    }

    /**
     * 构建 MinIO 客户端（纯本地对象构建，不发起任何网络请求）。
     * 单独方法便于测试注入/计数，不在任何全局锁内执行。
     */
    protected MinioClient createClient(SysFileConfig config) {
        return MinioClient.builder()
                .endpoint(config.getEndpoint())
                .credentials(config.getAccessKey(), config.getSecretKey())
                .region(config.getRegion())
                .build();
    }

    /** 包级可见：供测试断言缓存有界（不暴露到 FileStorage 接口）。 */
    int cachedClientCount() {
        return clientCache.size();
    }

    /**
     * 近似淘汰：超过 {@link #MAX_CACHED_CLIENTS} 时移除任意非当前 key 的条目。
     * ConcurrentHashMap 无法做访问序 LRU；配置类很小、超限极少发生，近似淘汰足够防止无界增长。
     */
    private void evictIfOverLimit(String keepKey) {
        while (clientCache.size() > MAX_CACHED_CLIENTS) {
            boolean removed = false;
            for (String k : clientCache.keySet()) {
                if (!k.equals(keepKey) && clientCache.remove(k) != null) {
                    removed = true;
                    break;
                }
            }
            if (!removed) {
                break;
            }
        }
    }

    @Override
    public String upload(InputStream inputStream, String relativePath, SysFileConfig config) {
        MinioClient client = clientFor(config);
        try {
            ensureBucket(client, config);
            client.putObject(PutObjectArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .stream(inputStream, -1, 10485760)
                    .build());
            return relativePath;
        } catch (Exception e) {
            throw new RuntimeException("MinIO 上传失败: " + relativePath, e);
        }
    }

    @Override
    public InputStream download(String relativePath, SysFileConfig config) {
        MinioClient client = clientFor(config);
        try {
            return client.getObject(GetObjectArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("MinIO 下载失败: " + relativePath, e);
        }
    }

    @Override
    public boolean delete(String relativePath, SysFileConfig config) {
        MinioClient client = clientFor(config);
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .build());
            return true;
        } catch (Exception e) {
            log.error("MinIO 删除失败: {}", relativePath, e);
            return false;
        }
    }

    @Override
    public boolean exists(String relativePath, SysFileConfig config) {
        MinioClient client = clientFor(config);
        try {
            client.statObject(StatObjectArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String getUrl(String relativePath, SysFileConfig config) {
        MinioClient client = clientFor(config);
        try {
            return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .method(Method.GET)
                    .expiry(7, TimeUnit.DAYS)
                    .build());
        } catch (Exception e) {
            return config.getEndpoint() + "/" + config.getBucket() + "/" + relativePath;
        }
    }

    @Override
    public String storageType() {
        return "minio";
    }

    private void ensureBucket(MinioClient client, SysFileConfig config) throws Exception {
        boolean exists = client.bucketExists(BucketExistsArgs.builder()
                .bucket(config.getBucket())
                .build());
        if (!exists) {
            client.makeBucket(MakeBucketArgs.builder()
                    .bucket(config.getBucket())
                    .build());
            log.info("MinIO bucket 已创建: {}", config.getBucket());
        }
    }
}
