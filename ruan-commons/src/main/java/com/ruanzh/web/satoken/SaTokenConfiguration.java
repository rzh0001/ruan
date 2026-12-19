package com.ruanzh.web.satoken;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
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
        // 请求入口解析一次登录态/LoginAccount 写入请求级上下文，数据权限方言直接读取，
        // 避免逐条 SQL 调 Sa-Token（Redis 往返）。必须在鉴权拦截器之前执行，只解析不阻断。
        registry.addInterceptor(new LoginAccountContextInterceptor())
                .order(90)
                .addPathPatterns("/api/**");

        SaInterceptor saInterceptor = new SaInterceptor(handle -> {
            StpUtil.checkLogin();
        });
        registry.addInterceptor(saInterceptor)
                .order(100)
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
        // 仅拦截已登录且会话带 mustChangePassword 标记的请求。
        registry.addInterceptor(new MustChangePasswordInterceptor())
                .order(110)
                .addPathPatterns("/api/**");
    }
}
