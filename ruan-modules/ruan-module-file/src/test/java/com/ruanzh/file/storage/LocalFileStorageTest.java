package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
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
    void downloadMissingFileThrowsWithPathMessage() {
        LocalFileStorage storage = new LocalFileStorage();
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> storage.download("missing.txt", config(tempDir.toString())));
        assertTrue(ex.getMessage().contains("文件不存在"), ex.getMessage());
    }

    @Test
    void deleteIOExceptionReturnsFalse() throws Exception {
        LocalFileStorage storage = new LocalFileStorage();
        // 传入非空目录：deleteIfExists 抛 DirectoryNotEmptyException，应被吞掉返回 false。
        Files.writeString(tempDir.resolve("keep.txt"), "x");
        assertFalse(storage.delete("", config(tempDir.toString())));
    }
}
