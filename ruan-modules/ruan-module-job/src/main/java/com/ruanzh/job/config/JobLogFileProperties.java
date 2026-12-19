package com.ruanzh.job.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import com.ruanzh.web.exception.BusinessException;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 定时任务运行日志读取配置。仅允许读取 {@code directory} 下以 {@code filePrefix} 开头的文件，
 * 不接受调用方传入路径，从根本上防止路径穿越与任意文件读取。
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
@ConfigurationProperties(prefix = "app.job-log")
public class JobLogFileProperties {

    /** 允许读取的日志目录，相对路径以应用工作目录为基准。 */
    private String directory = "logs";

    /** 允许读取的文件名前缀，与 logback-spring.xml 的日志文件名（logs/ruan-application.log）保持一致。 */
    private String filePrefix = "ruan-application.log";

    /** 归档保留天数，与 logback-spring.xml 的 maxHistory（7 天）对齐。 */
    private int retentionDays = 7;

    /** 单次读取返回的最大字节数。 */
    private long maxBytesPerRequest = 512L * 1024L;

    public String getDirectory() {
        return directory;
    }

    public void setDirectory(String directory) {
        this.directory = directory;
    }

    public String getFilePrefix() {
        return filePrefix;
    }

    public void setFilePrefix(String filePrefix) {
        this.filePrefix = filePrefix;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    public long getMaxBytesPerRequest() {
        return maxBytesPerRequest;
    }

    public void setMaxBytesPerRequest(long maxBytesPerRequest) {
        this.maxBytesPerRequest = maxBytesPerRequest;
    }

    /**
     * 解析配置目录并返回规范化后的实际路径。配置的绝对路径必须位于允许根目录内；
     * 相对路径按允许根目录解析。符号链接目标也必须位于根目录内，避免软链越权读取。
     *
     * @return 已校验的日志目录路径
     */
    public Path resolveAllowedDirectory() throws IOException {
        if (directory == null || directory.isBlank()) {
            throw new BusinessException("未配置运行日志目录");
        }
        Path root = resolveRoot();
        Path configured = Paths.get(directory.trim());
        if (!configured.isAbsolute()) {
            configured = root.resolve(configured);
        }
        Path resolved = configured.normalize();
        if (!resolved.startsWith(root)) {
            throw new BusinessException("日志目录路径非法");
        }
        Path realPath;
        try {
            realPath = Files.exists(resolved) ? resolved.toRealPath() : resolved;
        } catch (IOException e) {
            throw new BusinessException("日志目录路径非法");
        }
        if (!realPath.normalize().startsWith(root)) {
            throw new BusinessException("日志目录路径非法");
        }
        if (Files.exists(realPath, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(realPath)) {
            throw new BusinessException("日志目录路径非法");
        }
        return realPath;
    }

    /**
     * 判断文件名是否为允许读取的日志文件（活动文件或 Spring Boot 默认轮转归档，含 .gz/.zip）。
     *
     * @param fileName 待检查的文件名
     * @return 合法返回 true
     */
    public boolean isAllowedFileName(String fileName) {
        if (fileName == null || filePrefix == null || !fileName.startsWith(filePrefix)) {
            return false;
        }
        String suffix = fileName.substring(filePrefix.length());
        if (suffix.isEmpty()) {
            return true;
        }
        return suffix.matches("(?:\\.\\d{4}-\\d{2}-\\d{2}\\.\\d+|\\.\\d+)\\.(?:gz|zip)")
                || suffix.matches("\\.(?:gz|zip)");
    }

    private Path resolveRoot() throws IOException {
        String environmentRoot = System.getProperty("ruan.job.log.root");
        Path root = Paths.get(environmentRoot == null || environmentRoot.isBlank()
                ? "" : environmentRoot).toAbsolutePath().normalize();
        return Files.exists(root) ? root.toRealPath() : root;
    }
}
