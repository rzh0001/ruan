package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * 本地文件存储
 */
@Component
public class LocalFileStorage implements FileStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorage.class);

    @PostConstruct
    public void init() {
        log.info("本地文件存储初始化完成");
    }

    @Override
    public String upload(InputStream inputStream, String relativePath, SysFileConfig config) {
        Path baseDir = getBasePath(config);
        Path targetPath = baseDir.resolve(relativePath);

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.debug("文件已保存: {}", targetPath);
            return relativePath;
        } catch (IOException e) {
            throw new RuntimeException("文件上传失败: " + relativePath, e);
        }
    }

    @Override
    public InputStream download(String relativePath, SysFileConfig config) {
        Path fullPath = getBasePath(config).resolve(relativePath);
        try {
            return Files.newInputStream(fullPath);
        } catch (IOException e) {
            throw new RuntimeException("文件不存在: " + fullPath, e);
        }
    }

    @Override
    public boolean delete(String relativePath, SysFileConfig config) {
        Path fullPath = getBasePath(config).resolve(relativePath);
        try {
            return Files.deleteIfExists(fullPath);
        } catch (IOException e) {
            log.error("文件删除失败: {}", fullPath, e);
            return false;
        }
    }

    @Override
    public boolean exists(String relativePath, SysFileConfig config) {
        return Files.exists(getBasePath(config).resolve(relativePath));
    }

    @Override
    public String getUrl(String relativePath, SysFileConfig config) {
        return "/api/file/preview/" + relativePath;
    }

    @Override
    public String storageType() {
        return "local";
    }

    private Path getBasePath(SysFileConfig config) {
        String base = config.getBasePath();
        if (base == null || base.isBlank()) {
            base = "./uploads";
        }
        return Paths.get(base).toAbsolutePath().normalize();
    }
}
