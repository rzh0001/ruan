package com.ruanzh;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 应用配置属性
 * <p>
 * 映射 application.yml 中 app.* 配置项，包括公司信息、主机地址、
 * 邮件配置等应用级别的全局配置。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String host;
    private String company;
    private String support;
    private String[] excludes;
    private Email email = new Email();

    public String[] getExcludesOrEmpty() {
        return excludes != null ? excludes : new String[0];
    }

    @Data
    public static class Email {
        private String from = "noreply@ruanzh.com";
        private String personal = "RuanZH 团队";
        private boolean mockEnabled = false;
    }
}
