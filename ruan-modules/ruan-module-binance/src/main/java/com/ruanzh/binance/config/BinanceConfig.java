package com.ruanzh.binance.config;

import com.binance.connector.client.SpotClient;
import com.binance.connector.client.impl.SpotClientImpl;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Binance API 配置类
 */
@Data
@Slf4j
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

    /**
     * API Key
     */
    private String apiKey;

    /**
     * Secret Key
     */
    private String secretKey;

    /**
     * 创建公开 API 客户端（无需认证）
     * 用于访问 Binance 公开数据，如交易对信息、K线数据等
     */
    @Bean
    public SpotClient publicSpotClient() {
        log.info("Creating public SpotClient for accessing Binance public APIs");
        return new SpotClientImpl(baseUrl);
    }
}
