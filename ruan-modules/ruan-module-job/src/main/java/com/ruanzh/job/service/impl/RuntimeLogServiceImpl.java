package com.ruanzh.job.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.ruanzh.job.config.JobLogFileProperties;
import com.ruanzh.job.entity.vo.RuntimeLogFileVO;
import com.ruanzh.job.entity.vo.RuntimeLogVO;
import com.ruanzh.job.service.RuntimeLogService;
import com.ruanzh.util.SensitiveDataMasker;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 应用运行日志读取实现。
 *
 * <p>安全边界：目录与文件名均来自服务端配置与白名单，禁止路径穿越与任意文件读取；
 * 日志正文先按 traceId 精确过滤或按关键字/任务名过滤，再脱敏，最后按行数与字节数双重限量。
 * 归档文件（.gz/.zip）先解压到内存，读取上限仍受单次字节上限约束。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuntimeLogServiceImpl implements RuntimeLogService {

    /** 敏感字段模式：key=value、JSON 字段、Authorization 以及常见口令/验证码前缀。 */
    private static final Pattern SENSITIVE_PATTERN = Pattern.compile(
            "(?i)(password|passwd|pwd|secret|token|credential|code|captcha|verify[_-]?code|verification[_-]?code|access[_-]?key|secret[_-]?key|private[_-]?key|authorization|cookie|email|mobile|phone|id[_-]?card|idcard)"
                    + "(\\s*[:=]\\s*|\"\\s*:\\s*)(\"[^,\"}\\s]*\"|(?:Bearer\\s+)?[^\\s,;&}\"]+)");
    private static final Pattern BEARER_PATTERN = Pattern.compile("(?i)(?<=Bearer\\s+)[A-Za-z0-9._-]{6,}");
    private static final Pattern BASIC_PATTERN = Pattern.compile("(?i)Basic\\s+[A-Za-z0-9+/=]{8,}");
    /** 日志 pattern 中的 traceId 字段：形如 [8123ab...]，只允许十六进制字符或横线。 */
    private static final Pattern TRACE_ID_PATTERN = Pattern.compile("(?i)\\[([0-9a-f-]{8,64})\\]");
    private static final int DEFAULT_LINE_LIMIT = 200;
    private static final int MAX_LINE_LIMIT = 500;
    private static final int MAX_ARCHIVE_BYTES = 16L * 1024 * 1024 > Integer.MAX_VALUE
            ? Integer.MAX_VALUE : 16 * 1024 * 1024;

    private final JobLogFileProperties properties;

    @Override
    public List<RuntimeLogFileVO> listFiles() {
        Path directory = resolveDirectory();
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            return Collections.emptyList();
        }
        Instant cutoff = Instant.now().minus(properties.getRetentionDays(), ChronoUnit.DAYS);
        LocalDate cutoffDate = LocalDate.now().minusDays(properties.getRetentionDays());
        List<RuntimeLogFileVO> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> properties.isAllowedFileName(path.getFileName().toString()))
                    .filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                            && Files.isReadable(path))
                    .forEach(path -> {
                        try {
                            RuntimeLogFileVO summary = describeFile(path);
                            if (summary != null && isWithinRetention(path.getFileName().toString(), summary,
                                    cutoff, cutoffDate)) {
                                files.add(summary);
                            }
                        } catch (IOException e) {
                            log.warn("读取日志文件信息失败，已跳过：{}", path.getFileName());
                        }
                    });
        } catch (IOException e) {
            log.error("列出运行日志目录失败：{}", directory, e);
            throw new BusinessException("读取运行日志目录失败");
        }
        files.sort((left, right) -> {
            int byTime = Long.compare(right.lastModified(), left.lastModified());
            return byTime != 0 ? byTime : left.fileName().compareTo(right.fileName());
        });
        return files;
    }

    /** 归档按文件名日期判定保留期（无日期时回退 mtime），活动文件按 mtime 判定。 */
    private boolean isWithinRetention(String fileName, RuntimeLogFileVO summary,
                                      Instant cutoff, LocalDate cutoffDate) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\.(\\d{4}-\\d{2}-\\d{2})\\.\\d+\\.(?:gz|zip)$")
                .matcher(fileName);
        if (matcher.find()) {
            try {
                LocalDate fileDate = LocalDate.parse(matcher.group(1));
                return !fileDate.isBefore(cutoffDate);
            } catch (DateTimeParseException e) {
                return false;
            }
        }
        return Instant.ofEpochMilli(summary.lastModified()).isAfter(cutoff);
    }

    private RuntimeLogFileVO describeFile(Path path) throws IOException {
        String fileName = path.getFileName().toString();
        if (Files.isSymbolicLink(path)) {
            return null;
        }
        Path real = path.toRealPath();
        Path directory = resolveDirectory();
        if (!real.normalize().startsWith(directory)) {
            return null;
        }
        return new RuntimeLogFileVO(fileName, Files.size(real),
                Files.getLastModifiedTime(real).toMillis(),
                fileName.equals(properties.getFilePrefix()));
    }

    @Override
    public RuntimeLogVO read(String fileName, String keyword, String jobName, String traceId,
                             Integer lineLimit, Long offset) {
        String targetName = fileName == null || fileName.isBlank()
                ? properties.getFilePrefix() : fileName.trim();
        if (!properties.isAllowedFileName(targetName)) {
            throw new BusinessException("日志文件名非法");
        }
        Path directory = resolveDirectory();
        Path logFile = directory.resolve(targetName).normalize();
        if (!logFile.startsWith(directory) || !Files.isRegularFile(logFile, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(logFile)) {
            throw new BusinessException("运行日志文件不存在或不可读：" + targetName);
        }
        boolean archive = targetName.endsWith(".gz") || targetName.endsWith(".zip");
        byte[] content = archive ? readArchive(logFile) : readFileTail(logFile, offset, lineLimit);
        String segment = new String(content, StandardCharsets.UTF_8);
        List<String> lines = splitLines(segment);
        List<String> matched = filterAndMask(lines, keyword, jobName, traceId, normalizeLineLimit(lineLimit));
        String text = String.join("\n", matched);
        if (archive) {
            // 归档内容不变：首次返回全文，后续增量一律为空，避免实时轮询重复追加。
            boolean firstRead = offset == null || offset == 0L;
            return buildResult(firstRead ? text : "", content.length, targetName,
                    firstRead ? content.length : 0L, false);
        }
        long fileSize = resolveFileSize(logFile);
        long startOffset = offset == null ? 0L : Math.min(Math.max(offset, 0L), fileSize);
        long maxBytes = Math.max(1L, properties.getMaxBytesPerRequest());
        long readLength = Math.min(maxBytes, fileSize - startOffset);
        if (offset == null && readLength > 0) {
            startOffset = Math.max(0L, fileSize - readLength);
            readLength = fileSize - startOffset;
        }
        long nextOffset = startOffset + readLength;
        return buildResult(text, nextOffset, targetName,
                readLength, offset != null && nextOffset < fileSize);
    }

    /** 读取活动文件末尾字节；增量模式从指定偏移开始读取。 */
    private byte[] readFileTail(Path logFile, Long offset, Integer lineLimit) {
        long fileSize = resolveFileSize(logFile);
        long maxBytes = Math.max(1L, properties.getMaxBytesPerRequest());
        long startOffset = offset == null ? 0L : Math.min(Math.max(offset, 0L), fileSize);
        long readLength = Math.min(maxBytes, fileSize - startOffset);
        if (offset == null && readLength > 0) {
            startOffset = Math.max(0L, fileSize - readLength);
            readLength = fileSize - startOffset;
        }
        if (readLength <= 0) {
            return new byte[0];
        }
        byte[] buffer = new byte[(int) readLength];
        try (RandomAccessFile reader = new RandomAccessFile(logFile.toFile(), "r")) {
            reader.seek(startOffset);
            reader.readFully(buffer);
            return buffer;
        } catch (IOException e) {
            log.error("读取运行日志文件失败：{}", logFile, e);
            throw new BusinessException("读取运行日志失败");
        }
    }

    /** 解压归档文件并限制解压后大小，防止解压炸弹。 */
    private byte[] readArchive(Path archiveFile) {
        try (InputStream input = Files.newInputStream(archiveFile);
             ByteArrayOutputStreamLimited output = new ByteArrayOutputStreamLimited(MAX_ARCHIVE_BYTES)) {
            String name = archiveFile.getFileName().toString();
            if (name.endsWith(".gz")) {
                try (GZIPInputStream gzip = new GZIPInputStream(input)) {
                    gzip.transferTo(output);
                }
            } else {
                try (ZipInputStream zip = new ZipInputStream(input)) {
                    ZipEntry entry;
                    while ((entry = zip.getNextEntry()) != null) {
                        if (!entry.isDirectory()) {
                            zip.transferTo(output);
                            break;
                        }
                    }
                }
            }
            return output.toByteArray();
        } catch (IOException | IllegalStateException e) {
            log.error("解压运行日志归档失败：{}", archiveFile, e);
            throw new BusinessException("读取运行日志归档失败");
        }
    }

    private Path resolveDirectory() {
        try {
            return properties.resolveAllowedDirectory();
        } catch (IOException e) {
            log.error("解析运行日志目录失败", e);
            throw new BusinessException("日志文件路径非法");
        }
    }

    private long resolveFileSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            log.error("读取运行日志文件大小失败：{}", path, e);
            throw new BusinessException("读取运行日志失败");
        }
    }

    private int normalizeLineLimit(Integer lineLimit) {
        if (lineLimit == null || lineLimit <= 0) {
            return DEFAULT_LINE_LIMIT;
        }
        return Math.min(lineLimit, MAX_LINE_LIMIT);
    }

    /** 仅在完整行边界返回内容：残缺首行丢弃，残缺尾行留在字节流中供下次读取。 */
    private List<String> splitLines(String segment) {
        String normalized = segment.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        boolean startsAtBoundary = normalized.startsWith("\n");
        boolean endsWithNewline = normalized.endsWith("\n");
        String[] parts = normalized.split("\n", -1);
        int from = startsAtBoundary ? 1 : 0;
        int to = parts.length - (endsWithNewline ? 1 : 0);
        List<String> lines = new ArrayList<>();
        for (int index = from; index < to; index++) {
            lines.add(parts[index]);
        }
        return lines;
    }

    private List<String> filterAndMask(List<String> lines, String keyword, String jobName,
                                        String traceId, int limit) {
        String normalizedKeyword = normalize(keyword);
        String normalizedJobName = normalize(jobName);
        String normalizedTraceId = normalize(traceId);
        List<String> matched = new ArrayList<>();
        for (String line : lines) {
            if (line.isEmpty()) {
                continue;
            }
            // traceId 单独传入时只按日志字段精确匹配，忽略 keyword/jobName，避免正文误命中。
            if (!normalizedTraceId.isEmpty() && !matchesTraceId(line, normalizedTraceId)) {
                continue;
            }
            String masked = maskLine(line);
            if (normalizedTraceId.isEmpty() && !normalizedKeyword.isEmpty()
                    && !masked.toLowerCase(Locale.ROOT).contains(normalizedKeyword)) {
                continue;
            }
            if (normalizedTraceId.isEmpty() && !normalizedJobName.isEmpty()
                    && !masked.toLowerCase(Locale.ROOT).contains(normalizedJobName)) {
                continue;
            }
            matched.add(masked);
            if (matched.size() >= limit) {
                break;
            }
        }
        return matched;
    }

    /** 提取日志行方括号内的 traceId 并做完整值比较，不使用正文 substring 匹配。 */
    private boolean matchesTraceId(String line, String expectedTraceId) {
        Matcher matcher = TRACE_ID_PATTERN.matcher(line);
        while (matcher.find()) {
            if (expectedTraceId.equals(matcher.group(1).toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String maskLine(String line) {
        Matcher matcher = SENSITIVE_PATTERN.matcher(line);
        StringBuffer masked = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(masked, Matcher.quoteReplacement(matcher.group(1)
                    + matcher.group(2) + SensitiveDataMasker.MASK));
        }
        matcher.appendTail(masked);
        String result = BASIC_PATTERN.matcher(masked.toString())
                .replaceAll("Basic " + SensitiveDataMasker.MASK);
        return BEARER_PATTERN.matcher(result).replaceAll(SensitiveDataMasker.MASK);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private RuntimeLogVO buildResult(String content, long nextOffset, String fileName,
                                     long bytesRead, boolean hasMore) {
        return new RuntimeLogVO(content, nextOffset, fileName, bytesRead, hasMore);
    }

    /** 有界内存输出流：超过上限立即失败，避免解压炸弹占满堆内存。 */
    private static class ByteArrayOutputStreamLimited extends ByteArrayOutputStream {
        private final int limit;

        ByteArrayOutputStreamLimited(int limit) {
            this.limit = limit;
        }

        @Override
        public synchronized void write(byte[] bytes, int offset, int length) {
            if (size() + length > limit) {
                throw new IllegalStateException("归档解压结果超过大小上限");
            }
            super.write(bytes, offset, length);
        }

        @Override
        public synchronized void write(int value) {
            if (size() >= limit) {
                throw new IllegalStateException("归档解压结果超过大小上限");
            }
            super.write(value);
        }
    }
}
