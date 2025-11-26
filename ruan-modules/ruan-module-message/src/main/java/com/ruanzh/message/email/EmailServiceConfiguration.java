package com.ruanzh.message.email;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * EmailServiceConfiguration 邮件服务配置类
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
@RequiredArgsConstructor
public class EmailServiceConfiguration {

    /**
     * 真实邮件服务（当 mock-enabled=false 时使用）
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(MockEmailService.class)
    public EmailService emailService(EnjoyTemplateEmailService enjoyTemplateEmailService) {
        return enjoyTemplateEmailService;
    }
}
