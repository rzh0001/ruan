package com.ruanzh.auth.web;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.constant.Constants;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Set;

/**
 * 强制改密拦截器（首登强制改密 / 重置密码 / 密码过期共用）。
 * <p>
 * 会话带 mustChangePassword 标记时，只放行改密、查询当前账户、密码状态与登出接口，
 * 其余 /api/** 一律拒绝，避免「强制改密」只停留前端提示而被绕过。
 * 标记来源：`AuthServiceImpl.doFinishLogin` 对 `mustChangePassword=true` 或密码已过期
 * （`security.password.expire.days`）的账户写入同一会话标记，统一由本拦截器执行。
 * </p>
 *
 * <p><b>API Key 请求：</b>不建 Sa-Token 会话、无 mustChangePassword 标记，按请求属性
 * {@link ApiKeyAuth#ATTR_API_KEY_IDENTITY} 显式跳过（不调用 StpUtil，也不误伤无会话的
 * API Key 请求）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class MustChangePasswordInterceptor implements HandlerInterceptor {

    /** 未改密前允许访问的接口 */
    private static final Set<String> ALLOWED_PATHS = Set.of(
            "/api/auth/change-password",
            "/api/auth/account-info",
            "/api/auth/password-expired",
            "/api/auth/logout",
            // 公开的密码强度策略：强制改密弹窗需要它实时校验并展示规则，只读无敏感数据
            "/api/public/password-policy"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // API Key 请求：无 Sa-Token 会话、无 mustChangePassword 标记，直接跳过
        if (request != null && request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY) != null) {
            return true;
        }
        boolean login = StpUtil.isLogin();
        Object flag = login ? StpUtil.getSession().get(Constants.MUST_CHANGE_PASSWORD_KEY) : null;
        log.debug("首登改密拦截检查: path={}, login={}, flag={}", request.getRequestURI(), login, flag);
        if (!login) {
            return true;
        }
        if (!Boolean.TRUE.equals(flag)) {
            return true;
        }
        if (ALLOWED_PATHS.contains(request.getRequestURI())) {
            return true;
        }
        throw new BusinessException("必须先修改密码（首次登录或密码已过期），完成后方可使用其他功能");
    }
}
