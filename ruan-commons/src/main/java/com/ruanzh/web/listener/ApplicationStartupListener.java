package com.ruanzh.web.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 应用启动完成监听器
 * 在应用启动完成后打印访问地址和文档信息
 */
@Slf4j
@Component
public class ApplicationStartupListener implements ApplicationListener<ApplicationReadyEvent> {

    @Value("${server.port:8080}")
    private String port;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        Environment env = event.getApplicationContext().getEnvironment();
        String protocol = "http";
        
        // 检查是否启用了SSL
        if (env.getProperty("server.ssl.key-store") != null) {
            protocol = "https";
        }

        String hostAddress = "localhost";
        try {
            hostAddress = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            log.warn("无法获取本机IP地址，使用localhost");
        }

        // 处理context-path
        String contextPathFormatted = "";
        if (contextPath != null && !contextPath.isEmpty() && !"/".equals(contextPath)) {
            contextPathFormatted = contextPath;
        }

        log.info("\n----------------------------------------------------------");
        log.info("🎉 Ruan 后端应用启动成功！");
        log.info("----------------------------------------------------------");
        log.info("📱 应用名称: {}", env.getProperty("spring.application.name", "Ruan"));
        log.info("🌍 运行环境: {}", env.getProperty("spring.profiles.active", "default"));
        log.info("🚀 访问地址:");
        log.info("   本地访问: {}://localhost:{}{}", protocol, port, contextPathFormatted);
        log.info("   网络访问: {}://{}:{}{}", protocol, hostAddress, port, contextPathFormatted);
        log.info("📚 API文档:");
        log.info("   Swagger UI: {}://localhost:{}{}/swagger-ui.html", protocol, port, contextPathFormatted);
        log.info("   OpenAPI文档: {}://localhost:{}{}/v3/api-docs", protocol, port, contextPathFormatted);
        log.info("----------------------------------------------------------");
    }
}