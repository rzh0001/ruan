package com.ruanzh.web.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * logback-spring.xml 统一日志配置：所有输出带 MDC traceId（TraceIdFilter 写入），
 * 文件按天/按大小滚动并保留 7 天，与运行日志读取（app.job-log）对齐。
 */
class LogbackConfigurationTest {

    @Test
    void logbackSpringXml_rendersTraceIdAndConfiguresRollingFile() throws Exception {
        LoggerContext context = new LoggerContext();
        LogbackMDCAdapter mdc = new LogbackMDCAdapter();
        context.setMDCAdapter(mdc);
        JoranConfigurator configurator = new JoranConfigurator();
        configurator.setContext(context);
        configurator.doConfigure(locate("logback-spring.xml").toFile());

        Logger root = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        List<Appender<ILoggingEvent>> appenders = new ArrayList<>();
        root.iteratorForAppenders().forEachRemaining(appenders::add);

        ConsoleAppender<ILoggingEvent> console = appenders.stream()
                .filter(ConsoleAppender.class::isInstance).map(a -> (ConsoleAppender<ILoggingEvent>) a)
                .findFirst().orElseThrow(() -> new AssertionError("缺少 CONSOLE appender（默认控制台日志）"));
        PatternLayoutEncoder consoleEncoder = assertInstanceOf(PatternLayoutEncoder.class, console.getEncoder());
        assertTrue(consoleEncoder.getPattern().contains("%X{traceId"),
                "控制台 pattern 必须输出 MDC traceId: " + consoleEncoder.getPattern());

        RollingFileAppender<ILoggingEvent> file = appenders.stream()
                .filter(RollingFileAppender.class::isInstance).map(a -> (RollingFileAppender<ILoggingEvent>) a)
                .findFirst().orElseThrow(() -> new AssertionError("缺少 FILE 滚动 appender"));
        assertTrue(file.getFile().replace('\\', '/').endsWith("logs/ruan-application.log"),
                "文件日志路径需与 app.job-log.directory=logs/file-prefix=ruan-application.log 对齐: " + file.getFile());
        SizeAndTimeBasedRollingPolicy<?> policy =
                assertInstanceOf(SizeAndTimeBasedRollingPolicy.class, file.getRollingPolicy());
        assertTrue(policy.getMaxHistory() == 7, "日志保留天数需与 app.job-log.retention-days=7 对齐");
        PatternLayoutEncoder fileEncoder = assertInstanceOf(PatternLayoutEncoder.class, file.getEncoder());
        assertTrue(fileEncoder.getPattern().contains("%X{traceId"), "文件 pattern 也必须输出 traceId");

        // 行为：MDC 写入 traceId 后，日志行实际渲染出该值（无 traceId 时为空占位，不抛错）
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        console.setOutputStream(out);
        mdc.put("traceId", "trace-abc-123");
        root.info("hello trace");
        String rendered = out.toString(StandardCharsets.UTF_8);
        assertTrue(rendered.contains("[trace-abc-123]"), "日志行必须渲染 MDC traceId: " + rendered);
        assertTrue(rendered.contains("hello trace"), rendered);

        mdc.remove("traceId");
        out.reset();
        root.info("no trace");
        String withoutTrace = out.toString(StandardCharsets.UTF_8);
        assertTrue(withoutTrace.contains("[]"), "无 traceId 时应为空占位而非输出 null: " + withoutTrace);

        assertEquals(appenders.size(), 2, "仅 CONSOLE + FILE 两个 appender");
        // 不影响后续使用全局 LoggerFactory 的测试（本测试只操作独立 LoggerContext）
        assertTrue(LoggerFactory.getILoggerFactory() != context);
    }

    private static Path locate(String name) throws IOException {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 10 && dir != null; i++) {
            Path candidate = dir.resolve("ruan-starter/src/main/resources").resolve(name);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未找到配置文件: " + name + "（user.dir=" + System.getProperty("user.dir") + "）");
    }
}
