package com.ruanzh.message.email;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ruanzh.AppProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MockEmailService 只应输出摘要，任何正文/模板数据（含验证码）都不得进日志。
 *
 * @author ruanzh
 * @since 1.0
 */
class MockEmailServiceTest {

    private static final String CODE = "483921";

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;
    private Level originalLevel;

    @BeforeEach
    void attachAppender() {
        logger = (Logger) LoggerFactory.getLogger(MockEmailService.class);
        originalLevel = logger.getLevel();
        logger.setLevel(Level.DEBUG);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        logger.detachAppender(appender);
        appender.stop();
        logger.setLevel(originalLevel);
    }

    @Test
    void noEmailBodyOrTemplateDataIsLogged() {
        MockEmailService service = new MockEmailService(new AppProperties());
        Map<String, Object> data = new HashMap<>();
        data.put("verificationCode", CODE);
        data.put("activationUrl", "https://example.com/activate/" + CODE);

        service.sendTextEmail("user@example.com", "邮箱验证码", "您的验证码是 " + CODE);
        service.sendHtmlEmail("user@example.com", "验证码邮件", "<p>验证码 " + CODE + "</p>");
        service.sendTemplateEmail("user@example.com", "激活账户", "templates/email/activation.html", data);
        service.sendBatchEmails(new String[]{"a@example.com"}, "批量验证码", "templates/email/code.html", data);
        service.sendEmailWithAttachment("user@example.com", "附件通知", "验证码 " + CODE,
                "code.txt", new byte[]{1, 2, 3});

        String logs = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining(" | "));

        assertFalse(logs.contains(CODE), logs);
        assertFalse(logs.contains("您的验证码是"), logs);
        assertFalse(logs.contains("<p>验证码"), logs);
        assertTrue(logs.contains("user@example.com"));
        assertTrue(logs.contains("邮箱验证码"));
        assertTrue(logs.contains("templates/email/activation.html"));
    }
}
