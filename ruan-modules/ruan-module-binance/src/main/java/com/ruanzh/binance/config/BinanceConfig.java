package com.ruanzh.binance.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Binance API 配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.binance")
public class BinanceConfig {

    /**
     * API 基础 URL
     */
    private String baseUrl = "https://api.binance.com";

    /**
     * 是否启用测试网
     */
    private boolean testnet = false;
}
