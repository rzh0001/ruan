package com.ruanzh;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * ApplicationProperties TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "application")
public class ApplicationProperties {
    private String[] excludes;

    public String[] getExcludesOrEmpty() {
        return excludes != null ? excludes : new String[0];
    }

}
