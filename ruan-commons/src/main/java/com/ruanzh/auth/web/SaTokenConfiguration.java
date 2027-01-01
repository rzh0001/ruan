package com.ruanzh.auth.web;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token配置类
 * 
 * 配置策略说明：
 * 1. 基础路径、认证API等常用配置直接写在代码中（生产环境也需要）
 * 2. 测试性、环境特定的配置通过app.excludes配置文件管理
 * 3. 生产环境的app.excludes通常为空或只包含必要路径
 * 4. 开发环境的app.excludes包含Swagger等开发工具路径
 *
 * <p><b>API Key 认证链（请求级身份贯通，A 方案）：</b></p>
 * <ol>
 *     <li>{@code ApiKeyInterceptor}（order 85）：带 {@code X-Api-Key} 的请求在此完成签名认证，
 *         写请求属性 {@code API_KEY_IDENTITY / AUTH_TYPE=apikey / API_KEY_PUBLIC}（不建 Sa-Token 会话）；
 *         不带该请求头的请求直接放行（走原 web 链）；</li>
 *     <li>{@code LoginAccountContextInterceptor}（order 90）：API Key 请求按请求属性直接 bind 快照，
 *         否则原逻辑 resolveAndBind；afterCompletion 清理；</li>
 *     <li>{@code RequirePermissionInterceptor}（order 95）：{@code @RequirePermission} 权限码校验，
 *         读 {@code LoginAccountContext} 快照（web 与 API Key 都生效，缺快照 fail-closed）；</li>
 *     <li>{@code SaInterceptor}（order 100）：请求属性存在 {@code API_KEY_IDENTITY} 直接放行，
 *         否则 {@code StpUtil.checkLogin()}；</li>
 *     <li>{@code MustChangePasswordInterceptor}（order 110）：API Key 请求跳过。</li>
 * </ol>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class SaTokenConfiguration implements WebMvcConfigurer {

    private final AppProperties appProperties;

    // 注册 Sa-Token 的拦截器
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // API Key 认证拦截器（order 85，必须在 LoginAccountContextInterceptor 之前）：
        // 带 X-Api-Key 的请求在此完成签名认证并写请求属性；不带该头的请求直接放行（web 链）。
        // 注意：Cassini/CORS 预检（OPTIONS）不经过 controller，由 ApiKeyInterceptor 自行放行。
        registry.addInterceptor(new ApiKeyInterceptor())
                .order(InterceptorOrder.API_KEY)
                .addPathPatterns("/**")
                .excludePathPatterns("/error");

        // 请求入口解析一次登录态/LoginAccount 写入请求级上下文，数据权限方言直接读取，
        // 避免逐条 SQL 调 Sa-Token（Redis 往返）。必须在鉴权拦截器之前执行，只解析不阻断。
        // API Key 请求按请求属性 API_KEY_IDENTITY 直接 bind 快照（不建会话）。
        registry.addInterceptor(new LoginAccountContextInterceptor())
                .order(InterceptorOrder.LOGIN_ACCOUNT_CONTEXT)
                .addPathPatterns("/api/**");

        // @RequirePermission 权限码校验（order 95）：在 LoginAccountContextInterceptor(90) 绑定快照之后、
        // SaInterceptor(100) 之前；web 与 API Key 都生效，缺快照 fail-closed。
        registry.addInterceptor(new RequirePermissionInterceptor())
                .order(InterceptorOrder.REQUIRE_PERMISSION)
                .addPathPatterns("/api/**");

        SaInterceptor saInterceptor = new SaInterceptor(handle -> {
            // API Key 认证通过的请求（ApiKeyInterceptor 已写请求属性）直接放行，不要求 Sa-Token 会话；
            // web 请求（无属性）仍走 StpUtil.checkLogin()。
            if (isApiKeyAuthenticated()) {
                return;
            }
            StpUtil.checkLogin();
        });
        registry.addInterceptor(saInterceptor)
                .order(InterceptorOrder.LOGIN)
                .addPathPatterns("/**")
                // 基础路径放行（生产环境也需要）
                .excludePathPatterns("/")
                .excludePathPatterns("/error")
                .excludePathPatterns("/favicon.ico")

                // 公开API放行（生产环境也需要）
                .excludePathPatterns("/api/public/**")
                
                // 认证相关API放行（生产环境也需要）
                .excludePathPatterns("/api/auth/login")
                .excludePathPatterns("/api/auth/login-by-email")
                .excludePathPatterns("/api/auth/send-email-code")
                .excludePathPatterns("/api/auth/register")
                .excludePathPatterns("/api/auth/activate/*")
                .excludePathPatterns("/api/auth/health")
                
                // 配置文件中的额外放行路径（测试性、环境特定的配置）
                .excludePathPatterns(appProperties.getExcludesOrEmpty())
        ;

        // 首登强制改密拦截：必须放在鉴权拦截器之后（order 更大），
        // 仅拦截已登录且会话带 mustChangePassword 标记的请求；API Key 请求显式跳过。
        registry.addInterceptor(new MustChangePasswordInterceptor())
                .order(InterceptorOrder.MUST_CHANGE_PASSWORD)
                .addPathPatterns("/api/**");
    }

    /**
     * 当前请求是否已由 {@code ApiKeyInterceptor} 认证通过（请求属性 {@code API_KEY_IDENTITY} 存在）。
     *
     * <p>通过 {@link RequestContextHolder} 取请求属性，不读 Sa-Token 会话；无请求上下文（如直接
     * 调用 lambda 的单测）返回 false，走 {@code StpUtil.checkLogin()}。</p>
     */
    private static boolean isApiKeyAuthenticated() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return false;
        }
        HttpServletRequest request = attributes.getRequest();
        return request != null && request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY) != null;
    }
}
