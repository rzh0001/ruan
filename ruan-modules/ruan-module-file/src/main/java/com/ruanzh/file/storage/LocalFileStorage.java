package com.ruanzh.file.storage;

import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.web.exception.BusinessException;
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
        Path targetPath = resolveWithinBase(baseDir, relativePath);

        try {
            Path parent = targetPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.debug("文件已保存: {}", targetPath);
            return relativePath;
        } catch (IOException e) {
            // 异常文案不暴露服务器内部路径
            throw new RuntimeException("文件上传失败", e);
        }
    }

    @Override
    public InputStream download(String relativePath, SysFileConfig config) {
        Path fullPath = resolveWithinBase(getBasePath(config), relativePath);
        try {
            return Files.newInputStream(fullPath);
        } catch (IOException e) {
            throw new RuntimeException("文件不存在", e);
        }
    }

    @Override
    public boolean delete(String relativePath, SysFileConfig config) {
        Path fullPath = resolveWithinBase(getBasePath(config), relativePath);
        try {
            return Files.deleteIfExists(fullPath);
        } catch (IOException e) {
            log.error("文件删除失败: {}", fullPath, e);
            return false;
        }
    }

    @Override
    public boolean exists(String relativePath, SysFileConfig config) {
        return Files.exists(resolveWithinBase(getBasePath(config), relativePath));
    }

    /**
     * 在 baseDir 内解析相对路径，拒绝任何逃逸出根目录的路径（{@code ..}、绝对路径、符号链接式穿越等）。
     *
     * <p>校验方式：{@code baseDir.resolve(relativePath).normalize().startsWith(baseDir)}
     * （两端都是 {@code toAbsolutePath().normalize()} 后的规范路径）。非法路径统一抛
     * 「非法文件路径」，异常文案不包含任何服务器内部路径。</p>
     *
     * @param baseDir      存储根目录（已规范化）
     * @param relativePath 相对路径
     * @return 位于根目录内的规范路径
     */
    static Path resolveWithinBase(Path baseDir, String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new BusinessException("非法文件路径");
        }
        Path target = baseDir.resolve(relativePath).normalize();
        if (!target.startsWith(baseDir)) {
            log.warn("拒绝越界文件路径: relativePath={}", relativePath);
            throw new BusinessException("非法文件路径");
        }
        return target;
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
