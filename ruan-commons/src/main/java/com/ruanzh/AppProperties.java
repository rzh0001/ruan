package com.ruanzh;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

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
    /**
     * 前端访问 origin（如 dev 的 {@code http://localhost:3000}、生产的 {@code https://admin.example.com}）。
     * <p>邮件里给用户点击的链接（激活链接 {@code /activate/{token}}、登录入口、解封后入口）统一指向前端
     * origin，而不是后端 API 地址 {@code app.host}。前端与后端分离部署且端口不同，用后端地址拼出的
     * 链接在 dev 下（前端 3000 / 后端 8000）必然打不开。</p>
     */
    private String frontendUrl;
    private String company;
    private String support;
    private String[] excludes;
    private Email email = new Email();
    private Register register = new Register();
    private BootstrapAdmin bootstrapAdmin = new BootstrapAdmin();
    private Security security = new Security();
    private Cors cors = new Cors();

    public String[] getExcludesOrEmpty() {
        return excludes != null ? excludes : new String[0];
    }

    /**
     * 返回邮件等用户可点击链接使用的前端 origin（尾部斜杠已归一化为无斜杠）。
     * <p>未显式配置 {@code app.frontend-url} 时回退到 {@code app.host}（保持旧部署兼容），
     * 但配置加载时应当显式提供 {@code app.frontend-url}（dev/prod 的 application-*.yml 均已配置）。</p>
     */
    public String getFrontendUrlNoTrailingSlash() {
        return stripTrailingSlash(frontendUrl != null && !frontendUrl.isBlank() ? frontendUrl : host);
    }

    /** 去掉 URL 尾部的斜杠，保证拼接 {@code /activate/{token}} 等路径时不会出现双斜杠。 */
    public static String stripTrailingSlash(String url) {
        if (url == null) {
            return null;
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    @Data
    public static class Email {
        private String from = "noreply@ruanzh.com";
        private String personal = "RuanZH 团队";
        private boolean mockEnabled = false;
    }

    /**
     * 注册行为配置。
     *
     * @author ruanzh
     * @since 1.0
     */
    @Data
    public static class Register {
        /** true=注册后直接激活（本地测试）；false=走邮件激活流程（生产默认）。 */
        private boolean autoActivate = false;
    }

    /**
     * 安全相关配置（可信代理等）。
     *
     * @author ruanzh
     * @since 1.0
     */
    @Data
    public static class Security {
        /**
         * 可信反向代理列表（精确 IP 或 CIDR，如 {@code 10.0.0.0/8}、{@code 127.0.0.1}）。
         * 只有 TCP 对端（remoteAddr）命中此列表时，才解析 X-Forwarded-For / X-Real-IP；
         * 为空表示不信任任何转发头（一律使用 remoteAddr）。生产通过环境变量 TRUSTED_PROXIES 注入。
         */
        private List<String> trustedProxies = new ArrayList<>();
    }

    /**
     * CORS 配置（显式来源白名单，禁止「通配 + 携带凭证」）。
     *
     * @author ruanzh
     * @since 1.0
     */
    @Data
    public static class Cors {
        /** 允许的精确 Origin 列表，如 https://admin.example.com。 */
        private List<String> allowedOrigins = new ArrayList<>();
        /** 允许的 Origin 模式（仅用于开发环境 localhost:* 这类受限白名单），生产不要使用 "*"。 */
        private List<String> allowedOriginPatterns = new ArrayList<>();
    }

    /**
     * 出厂超管初始口令配置。
     * <p>V1 种子账号 admin 的 BCrypt hash 属于历史迁移，不再作为运行时默认口令；
     * 启动时由 BootstrapAdminInitializer 用本配置覆盖，且强制首登改密。</p>
     *
     * @author ruanzh
     * @since 1.0
     */
    @Data
    public static class BootstrapAdmin {
        /** 初始口令；无默认值。生产必须由环境变量 BOOTSTRAP_ADMIN_PASSWORD 注入。 */
        private String password;
    }
}
