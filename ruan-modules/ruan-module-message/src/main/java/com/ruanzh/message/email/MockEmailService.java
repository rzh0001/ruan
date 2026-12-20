package com.ruanzh.message.email;

import com.ruanzh.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * MockEmailService
 * <p>仅输出收件人/主题/模板等摘要，绝不输出正文、模板数据或验证码。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.email.mock-enabled", havingValue = "true")
public class MockEmailService implements EmailService {

    private final AppProperties appProperties;

    @Override
    public void sendTextEmail(String to, String subject, String content) {
        log.info("📧 [MOCK] 发送文本邮件 - 发件人: {}, 收件人: {}, 主题: {}",
                appProperties.getEmail().getFrom(), to, subject);
    }

    @Override
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        log.info("📧 [MOCK] 发送HTML邮件 - 发件人: {}, 收件人: {}, 主题: {}",
                appProperties.getEmail().getFrom(), to, subject);
    }

    @Override
    public void sendTemplateEmail(String to, String subject, String templateName, Map<String, Object> templateData) {
        log.info("📧 [MOCK] 发送模板邮件 - 发件人: {}, 收件人: {}, 主题: {}, 模板: {}",
                appProperties.getEmail().getFrom(), to, subject, templateName);
    }

    @Override
    public void sendBatchEmails(String[] toList, String subject, String templateName, Map<String, Object> templateData) {
        log.info("📧 [MOCK] 批量发送邮件 - 发件人: {}, 收件人数量: {}, 主题: {}",
                appProperties.getEmail().getFrom(), toList.length, subject);
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String content,
                                        String attachmentName, byte[] attachment) {
        log.info("📧 [MOCK] 发送带附件邮件 - 发件人: {}, 收件人: {}, 主题: {}, 附件: {} ({} bytes)",
                appProperties.getEmail().getFrom(), to, subject, attachmentName, attachment.length);
    }
}
