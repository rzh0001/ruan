package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import io.minio.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 文件存储（S3 兼容）
 */
public class MinioFileStorage implements FileStorage {

    private static final Logger log = LoggerFactory.getLogger(MinioFileStorage.class);

    private MinioClient minioClient;

    @PostConstruct
    public void init() {
        log.info("MinIO 文件存储初始化完成");
    }

    @Override
    public String upload(InputStream inputStream, String relativePath, SysFileConfig config) {
        ensureClient(config);
        try {
            ensureBucket(config);
            minioClient.putObject(PutObjectArgs.builder()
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
        ensureClient(config);
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(config.getBucket())
                    .object(relativePath)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("MinIO 下载失败: " + relativePath, e);
        }
    }

    @Override
    public boolean delete(String relativePath, SysFileConfig config) {
        ensureClient(config);
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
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
        ensureClient(config);
        try {
            minioClient.statObject(StatObjectArgs.builder()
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
        ensureClient(config);
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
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

    private void ensureClient(SysFileConfig config) {
        if (minioClient == null) {
            synchronized (this) {
                if (minioClient == null) {
                    minioClient = MinioClient.builder()
                            .endpoint(config.getEndpoint())
                            .credentials(config.getAccessKey(), config.getSecretKey())
                            .region(config.getRegion())
                            .build();
                }
            }
        }
    }

    private void ensureBucket(SysFileConfig config) throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                .bucket(config.getBucket())
                .build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder()
                    .bucket(config.getBucket())
                    .build());
            log.info("MinIO bucket 已创建: {}", config.getBucket());
        }
    }
}
