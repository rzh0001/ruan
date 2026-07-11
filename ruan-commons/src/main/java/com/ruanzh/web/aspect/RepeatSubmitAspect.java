package com.ruanzh.web.aspect;

import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.annotation.RepeatSubmit;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static cn.dev33.satoken.stp.StpUtil.getLoginId;
import static cn.dev33.satoken.stp.StpUtil.isLogin;

/**
 * 防重复提交切面
 * <p>
 * 拦截所有标注了 {@link RepeatSubmit} 的 Controller 方法，
 * 通过 Redis 实现分布式锁粒度的防重复控制。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RepeatSubmitAspect {

    private static final String REPEAT_SUBMIT_KEY_PREFIX = "repeat:submit:";

    private final RedisUtil redisUtil;

    @Around("@annotation(repeatSubmit)")
    public Object around(ProceedingJoinPoint joinPoint, RepeatSubmit repeatSubmit) throws Throwable {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return joinPoint.proceed();
        }

        // 未登录用户不做防重复检查 —— 无法区分不同用户，误拦截率太高
        if (!isAuthenticated()) {
            return joinPoint.proceed();
        }

        String userId = resolveUserId();
        String uri = request.getMethod() + ":" + request.getRequestURI();
        String bodyHash = hashArgs(joinPoint.getArgs());
        String key = REPEAT_SUBMIT_KEY_PREFIX + userId + ":" + uri + ":" + bodyHash;

        boolean locked = redisUtil.setIfAbsent(key, "1", repeatSubmit.value());
        if (!locked) {
            log.warn("检测到重复提交: key={}", key);
            throw new BusinessException(repeatSubmit.message());
        }

        try {
            return joinPoint.proceed();
        } catch (Exception e) {
            // 业务异常不清理 key，让锁自然过期，防止接口异常时绕过限制
            throw e;
        }
    }

    /**
     * 判断当前请求是否已登录
     */
    private static boolean isAuthenticated() {
        try {
            return isLogin();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 解析当前登录用户 ID
     */
    private static String resolveUserId() {
        return getLoginId().toString();
    }

    /**
     * 对方法参数做 SHA-256 哈希，用于区分不同请求体
     */
    private static String hashArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "noargs";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (Object arg : args) {
                if (arg != null) {
                    md.update(arg.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 对所有 JDK 都是必实现的，理论上不会到这里
            return String.valueOf(args.length);
        }
    }

    private static HttpServletRequest getRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }
}
