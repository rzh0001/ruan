package com.ruanzh.file.storage;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 存储实现必须都注册进 Spring 容器：FileServiceImpl/FileOrchestrationService 通过 {@code List<FileStorage>}
 * 收集并按 storageType 路由；MinioFileStorage 若缺 @Component，{@code storage_type=minio} 会抛「不支持的存储类型」。
 */
class FileStorageRegistrationTest {

    @Test
    void springContainerExposesBothLocalAndMinioFileStorageBeans() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(LocalFileStorage.class, MinioFileStorage.class);
            context.refresh();

            Map<String, FileStorage> beans = context.getBeansOfType(FileStorage.class);
            assertEquals(2, beans.size(), "容器必须同时提供 local 与 minio 两种 FileStorage");
            assertInstanceOf(LocalFileStorage.class, beans.get("localFileStorage"));
            assertInstanceOf(MinioFileStorage.class, beans.get("minioFileStorage"));

            assertTrue(beans.values().stream().anyMatch(s -> "local".equals(s.storageType())),
                    "local 存储类型必须可被 FileServiceImpl 路由到");
            assertTrue(beans.values().stream().anyMatch(s -> "minio".equals(s.storageType())),
                    "minio 存储类型必须可被 FileServiceImpl 路由到（否则 storage_type=minio 抛不支持的存储类型）");
        }
    }
}
