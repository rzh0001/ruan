package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** {@link LocalFileStorage} 本地上传、下载、删除与路径回退。 */
class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private SysFileConfig config(String basePath) {
        SysFileConfig config = new SysFileConfig();
        config.setBasePath(basePath);
        return config;
    }

    @Test
    void uploadDownloadExistsAndDelete_roundTrip() throws Exception {
        LocalFileStorage storage = new LocalFileStorage();
        SysFileConfig config = config(tempDir.toString());
        String relative = "2026/12/test.txt";

        assertEquals(relative, storage.upload(
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)), relative, config));
        assertTrue(storage.exists(relative, config));
        assertTrue(Files.exists(tempDir.resolve(relative)));

        try (InputStream in = storage.download(relative, config)) {
            assertEquals("hello", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }

        assertTrue(storage.delete(relative, config));
        assertFalse(storage.exists(relative, config));
        assertFalse(storage.delete(relative, config));
        assertEquals("/api/file/preview/" + relative, storage.getUrl(relative, config));
        assertEquals("local", storage.storageType());
    }

    @Test
    void blankBasePathFallsBackToUploadsDirectory() {
        LocalFileStorage storage = new LocalFileStorage();
        assertEquals("/api/file/preview/a.txt", storage.getUrl("a.txt", config("  ")));
    }

    @Test
    void downloadMissingFileThrowsGenericMessageWithoutInternalPath() {
        LocalFileStorage storage = new LocalFileStorage();
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> storage.download("missing.txt", config(tempDir.toString())));
        assertEquals("文件不存在", ex.getMessage());
        assertFalse(ex.getMessage().contains(tempDir.toString()), "异常文案不得暴露服务器内部路径");
    }

    @Test
    void deleteIOExceptionReturnsFalse() throws Exception {
        LocalFileStorage storage = new LocalFileStorage();
        // 传入非空目录：deleteIfExists 抛 DirectoryNotEmptyException，应被吞掉返回 false。
        Files.createDirectories(tempDir.resolve("sub"));
        Files.writeString(tempDir.resolve("sub/keep.txt"), "x");
        assertFalse(storage.delete("sub", config(tempDir.toString())));
    }

    @Test
    void pathTraversalAndAbsolutePathsAreRejectedForAllOperations() throws Exception {
        LocalFileStorage storage = new LocalFileStorage();
        Path base = tempDir.resolve("base");
        Files.createDirectories(base);
        SysFileConfig config = config(base.toString());
        Path outside = tempDir.resolve("outside.txt");
        Files.writeString(outside, "secret");

        String[] illegalPaths = {
                "../outside.txt",
                "a/../../outside.txt",
                outside.toAbsolutePath().toString(),
                "/etc/passwd",
                ""
        };
        for (String path : illegalPaths) {
            BusinessException uploadEx = assertThrows(BusinessException.class,
                    () -> storage.upload(new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)),
                            path, config), "upload 必须拒绝越界路径: " + path);
            assertEquals("非法文件路径", uploadEx.getMessage());
            assertThrows(BusinessException.class, () -> storage.download(path, config), "download: " + path);
            assertThrows(BusinessException.class, () -> storage.delete(path, config), "delete: " + path);
            assertThrows(BusinessException.class, () -> storage.exists(path, config), "exists: " + path);
        }
        // 越界目标绝不能被写入/删除
        assertEquals("secret", Files.readString(outside));
        assertFalse(Files.exists(tempDir.resolve("a").resolve("outside.txt")));

        // 正常相对路径仍然允许
        String ok = "2026/12/inside.txt";
        storage.upload(new ByteArrayInputStream("ok".getBytes(StandardCharsets.UTF_8)), ok, config);
        assertTrue(storage.exists(ok, config));
        assertEquals("ok", Files.readString(base.resolve(ok)));
    }

    @Test
    void uploadIOException_returnsGenericMessageWithoutInternalPath() throws Exception {
        LocalFileStorage storage = new LocalFileStorage();
        Path base = tempDir.resolve("base2");
        // 目标路径是已存在的非空目录 → Files.copy(REPLACE_EXISTING) 抛 FileSystemException 走 IOException 分支
        Files.createDirectories(base.resolve("conflict-dir"));
        Files.writeString(base.resolve("conflict-dir/keep.txt"), "x");
        SysFileConfig config = config(base.toString());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> storage.upload(new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)),
                        "conflict-dir", config));
        assertEquals("文件上传失败", ex.getMessage());
        assertFalse(ex.getMessage().contains(tempDir.toString()), "异常文案不得暴露服务器内部路径");
    }
}
