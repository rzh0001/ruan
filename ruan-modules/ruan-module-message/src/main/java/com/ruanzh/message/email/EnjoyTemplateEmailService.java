package com.ruanzh.message.email;

import com.jfinal.template.Engine;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * EnjoyTemplateEmailService Enjoy引擎邮件服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.email.mock-enabled", havingValue = "false", matchIfMissing = true)
public class EnjoyTemplateEmailService implements EmailService {

    @Value("${spring.mail.username}")
    private String mailFrom;

    private final JavaMailSender mailSender;
    private final Engine emailEngine;

    @Override
    public void sendTextEmail(String to, String subject, String content) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, false); // false 表示文本格式
            helper.setFrom(mailFrom, "RuanZH");

            mailSender.send(message);
            log.debug("文本邮件发送成功: {} - {}", to, subject);

        } catch (Exception e) {
            log.error("邮件发送失败: {} - {}", to, subject, e);
            throw new RuntimeException("邮件发送失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // true 表示HTML格式
            helper.setFrom(mailFrom, "RuanZH");

            mailSender.send(message);
            log.debug("HTML邮件发送成功: {} - {}", to, subject);

        } catch (Exception e) {
            log.error("HTML邮件发送失败: {} - {}", to, subject, e);
            throw new RuntimeException("HTML邮件发送失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void sendTemplateEmail(String to, String subject, String templateName, Map<String, Object> templateData) {
        try {
            // 渲染模板
            String emailContent = emailEngine.getTemplate(templateName).renderToString(templateData);

            // 发送HTML邮件
            sendHtmlEmail(to, subject, emailContent);
            log.debug("模板邮件发送成功: {} - {} - {}", to, subject, templateName);

        } catch (Exception e) {
            log.error("模板邮件发送失败: {} - {} - {}", to, subject, templateName, e);
            throw new RuntimeException("模板邮件发送失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void sendBatchEmails(String[] toList, String subject, String templateName, Map<String, Object> templateData) {
        for (String to : toList) {
            try {
                sendTemplateEmail(to, subject, templateName, templateData);
            } catch (Exception e) {
                log.error("批量邮件发送失败: {}", to, e);
                // 继续发送其他邮件，不中断批量发送
            }
        }
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String content,
                                        String attachmentName, byte[] attachment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);
//            helper.setFrom("noreply@ruanzh.com", "RuanZH");

            // 添加附件
            helper.addAttachment(attachmentName, () -> new java.io.ByteArrayInputStream(attachment));

            mailSender.send(message);
            log.debug("带附件邮件发送成功: {} - {}", to, subject);

        } catch (Exception e) {
            log.error("带附件邮件发送失败: {} - {}", to, subject, e);
            throw new RuntimeException("带附件邮件发送失败: " + e.getMessage(), e);
        }
    }
}
