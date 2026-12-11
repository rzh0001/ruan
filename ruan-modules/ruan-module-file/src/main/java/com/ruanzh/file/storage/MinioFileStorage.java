package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import io.minio.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 文件存储（S3 兼容）
 */
public class MinioFileStorage implements FileStorage {

    private static final Logger log = LoggerFactory.getLogger(MinioFileStorage.class);

    /** 客户端缓存上限：真实存储配置远少于此值；超出后按 LRU 淘汰最久未用的客户端。 */
    private static final int MAX_CACHED_CLIENTS = 16;

    /**
     * 按存储配置缓存客户端（有界 LRU）。
     * 旧实现用单个 minioClient + 双重检查锁，第一次调用就把客户端绑定到首个配置的
     * endpoint/凭据；当存在多套存储配置时会用错误的凭据访问错误的桶（越权/串数据）。
     * 这里改为按配置指纹隔离客户端；用 access-order LinkedHashMap 实现有界 LRU，
     * 避免凭据轮换/配置反复变更时旧客户端永久驻留导致无界增长。
     * clientFor 内以 synchronized 保护 get+put 与 LRU 顺序调整（access-order 下 get 会改结构）。
     */
    private final Map<String, MinioClient> clientCache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, MinioClient> eldest) {
            return size() > MAX_CACHED_CLIENTS;
        }
    };

    @PostConstruct
    public void init() {
        log.info("MinIO 文件存储初始化完成");
    }

    private MinioClient clientFor(SysFileConfig config) {
        String key = String.valueOf(config.getEndpoint()) + '|'
                + String.valueOf(config.getAccessKey()) + '|'
                + String.valueOf(config.getSecretKey()) + '|'
                + String.valueOf(config.getRegion());
        synchronized (clientCache) {
            MinioClient cached = clientCache.get(key); // access-order：命中即移到队尾
            if (cached != null) {
                return cached;
            }
            MinioClient created = MinioClient.builder()
                    .endpoint(config.getEndpoint())
                    .credentials(config.getAccessKey(), config.getSecretKey())
                    .region(config.getRegion())
                    .build();
            clientCache.put(key, created);
            return created;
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
