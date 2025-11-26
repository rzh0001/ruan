package com.ruanzh.message.email;

import java.util.Map;

/**
 * EmailService 邮件服务接口
 *
 * @author ruanzh
 * @since 1.0
 */

public interface EmailService {

    /**
     * 发送简单文本邮件
     */
    void sendTextEmail(String to, String subject, String content);

    /**
     * 发送HTML邮件
     */
    void sendHtmlEmail(String to, String subject, String htmlContent);

    /**
     * 发送模板邮件
     */
    void sendTemplateEmail(String to, String subject, String templateName, Map<String, Object> templateData);

    /**
     * 批量发送邮件
     */
    void sendBatchEmails(String[] toList, String subject, String templateName, Map<String, Object> templateData);

    /**
     * 发送带附件的邮件
     */
    void sendEmailWithAttachment(String to, String subject, String content,
                                 String attachmentName, byte[] attachment);
}
