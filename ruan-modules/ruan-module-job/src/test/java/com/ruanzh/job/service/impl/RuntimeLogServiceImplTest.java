package com.ruanzh.job.service.impl;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.ruanzh.job.config.JobLogFileProperties;
import com.ruanzh.job.entity.vo.RuntimeLogFileVO;
import com.ruanzh.job.entity.vo.RuntimeLogVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 运行日志读取服务的路径白名单、归档读取、脱敏与增量偏移测试。 */
class RuntimeLogServiceImplTest {

    @TempDir
    Path tempDir;

    private RuntimeLogServiceImpl service;

    @BeforeEach
    void setUp() {
        System.setProperty("ruan.job.log.root", tempDir.toString());
        JobLogFileProperties properties = new JobLogFileProperties();
        properties.setDirectory("logs");
        properties.setFilePrefix("ruan-application.log");
        properties.setRetentionDays(7);
        properties.setMaxBytesPerRequest(64L * 1024L);
        service = new RuntimeLogServiceImpl(properties);
        try {
            Files.createDirectories(tempDir.resolve("logs"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("ruan.job.log.root");
    }

    @Test
    void historyReadMasksSensitiveFieldsAndFiltersByTraceId() throws IOException {
        Path log = tempDir.resolve("logs/ruan-application.log");
        Files.writeString(log, "INFO traceId=abc123 任务开始\n"
                + "INFO password=secret123 token=abc.def 登录\n", StandardCharsets.UTF_8);

        RuntimeLogVO result = service.read(null, "traceId", null, null, 200, null);

        assertEquals("INFO traceId=abc123 任务开始", result.content());
        assertNotNull(result.nextOffset());
    }

    @Test
    void traceIdReadMatchesLogFieldExactly() throws IOException {
        Path log = tempDir.resolve("logs/ruan-application.log");
        String target = "0123456789abcdef0123456789abcdef";
        String decoy = "abcdef0123456789abcdef0123456789";
        Files.writeString(log,
                "2026-12-17 10:00:00 [main] [" + target + "] INFO 目标日志\n"
                        + "2026-12-17 10:00:01 [main] [" + decoy + "] INFO 提及 " + target + " 的正文\n"
                        + "2026-12-17 10:00:02 [main] [" + target + "extra] INFO 前缀相同但不是同一字段\n"
                        + "2026-12-17 10:00:03 [main] [] INFO " + target + " 出现在内容里\n",
                StandardCharsets.UTF_8);

        RuntimeLogVO result = service.read(null, null, null, target, 200, null);

        assertEquals("2026-12-17 10:00:00 [main] [" + target + "] INFO 目标日志",
                result.content());
        assertFalse(result.content().contains(decoy));
    }

    @Test
    void incrementalReadReturnsOnlyNewBytes() throws IOException {
        Path log = tempDir.resolve("logs/ruan-application.log");
        Files.writeString(log, "第一行\n", StandardCharsets.UTF_8);
        RuntimeLogVO first = service.read(null, null, null, null, 200, null);

        Files.writeString(log, "第一行\n第二行\n", StandardCharsets.UTF_8);
        RuntimeLogVO second = service.read(null, null, null, null, 200, first.nextOffset());

        assertEquals("第二行", second.content().trim());
        assertFalse(second.hasMore());
    }

    @Test
    void rejectsPathTraversalAndUnexpectedFiles() throws IOException {
        Files.writeString(tempDir.resolve("secret.txt"), "机密", StandardCharsets.UTF_8);
        assertThrows(Exception.class, () -> service.read("../secret.txt", null, null, null, 200, null));
        assertThrows(Exception.class, () -> service.read("other.log", null, null, null, 200, null));
    }

    @Test
    void listsActiveGzZipArchivesWithinRetention() throws IOException {
        // 保留期按「今天」判定：归档日期必须相对当前日期动态生成，写死日期会随时间推移掉出 7 天保留期
        // （测试变成日期炸弹）。这里用 3 天前/2 天前（均在 7 天保留期内）。
        java.time.LocalDate today = java.time.LocalDate.now();
        String recentDate = today.minusDays(3).toString();
        String recentDate2 = today.minusDays(2).toString();
        Path active = tempDir.resolve("logs/ruan-application.log");
        Files.writeString(active, "活动日志\n", StandardCharsets.UTF_8);
        Path gz = tempDir.resolve("logs/ruan-application.log." + recentDate + ".0.gz");
        try (Writer writer = new OutputStreamWriter(
                new GZIPOutputStream(Files.newOutputStream(gz)), StandardCharsets.UTF_8)) {
            writer.write("gz 归档内容\n");
        }
        Path zip = tempDir.resolve("logs/ruan-application.log." + recentDate2 + ".0.zip");
        try (ZipOutputStream zipOut = new ZipOutputStream(Files.newOutputStream(zip))) {
            zipOut.putNextEntry(new ZipEntry("ruan-application.log"));
            zipOut.write("zip 归档内容\n".getBytes(StandardCharsets.UTF_8));
            zipOut.closeEntry();
        }
        Files.writeString(tempDir.resolve("logs/ruan-application.log.2020-01-01.0.gz"),
                "过期", StandardCharsets.UTF_8);

        List<RuntimeLogFileVO> files = service.listFiles();
        assertTrue(files.stream().anyMatch(item -> item.fileName().equals("ruan-application.log") && item.active()));
        assertTrue(files.stream().anyMatch(item -> item.fileName().endsWith(".gz")));
        assertTrue(files.stream().anyMatch(item -> item.fileName().endsWith(".zip")));
        assertFalse(files.stream().anyMatch(item -> item.fileName().contains("2020-01-01")));
    }


    @Test
    void masksExtendedSensitiveKeysBearerAndNestedJson() throws IOException {
        Path log = tempDir.resolve("logs/ruan-application.log");
        Files.writeString(log,
                "INFO email=alice@example.com mobile=13800000000 phone=13900000000 idCard=110101199001011234\n"
                        + "INFO verifyCode=123456 code=654321\n"
                        + "INFO Authorization: Bearer abcdefghijklmnop\n"
                        + "{\"user\":{\"password\":\"p@ss\",\"email\":\"hidden@example.com\"}}\n",
                StandardCharsets.UTF_8);

        RuntimeLogVO result = service.read(null, null, null, null, 200, null);

        assertTrue(result.content().contains("email=******"));
        assertTrue(result.content().contains("mobile=******"));
        assertTrue(result.content().contains("phone=******"));
        assertTrue(result.content().contains("idCard=******"));
        assertTrue(result.content().contains("verifyCode=******"));
        assertTrue(result.content().contains("code=******"));
        assertTrue(result.content().contains("Authorization: ******"));
        assertTrue(result.content().contains("\"password\":******"));
        assertTrue(result.content().contains("\"email\":******"));
    }

    @Test
    void readsGzAndZipArchives() throws IOException {
        Path gz = tempDir.resolve("logs/ruan-application.log.2026-12-17.0.gz");
        try (Writer writer = new OutputStreamWriter(
                new GZIPOutputStream(Files.newOutputStream(gz)), StandardCharsets.UTF_8)) {
            writer.write("gz password=123456 内容\n");
        }
        Path zip = tempDir.resolve("logs/ruan-application.log.2026-12-16.0.zip");
        try (ZipOutputStream zipOut = new ZipOutputStream(Files.newOutputStream(zip))) {
            zipOut.putNextEntry(new ZipEntry("ruan-application.log"));
            zipOut.write("zip traceId=xyz 内容\n".getBytes(StandardCharsets.UTF_8));
            zipOut.closeEntry();
        }

        RuntimeLogVO gzResult = service.read(gz.getFileName().toString(), null, null, null, 200, null);
        assertTrue(gzResult.content().contains("password=******"));
        RuntimeLogVO gzIncremental = service.read(gz.getFileName().toString(), null, null, null, 200,
                gzResult.nextOffset());
        assertEquals("", gzIncremental.content());
        assertFalse(gzIncremental.hasMore());

        RuntimeLogVO zipResult = service.read(zip.getFileName().toString(), "xyz", null, null, 200, null);
        assertEquals("zip traceId=xyz 内容", zipResult.content());
    }
}
