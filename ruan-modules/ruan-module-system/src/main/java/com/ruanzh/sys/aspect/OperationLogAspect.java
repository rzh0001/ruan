package com.ruanzh.sys.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.service.SysOperationLogService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.util.SensitiveDataMasker;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * {@link OperationLog} 的审计切面。
 *
 * <p>核心约束：</p>
 * <ol>
 *   <li>业务方法先执行，成功/失败都会记录；失败时<b>先落库再原样抛出业务异常</b>，绝不吞异常；</li>
 *   <li>切面自身（取登录人、脱敏、落库等）的任何异常只 {@code log.error}，不改变业务返回值或异常；</li>
 *   <li>落库走 {@link SysOperationLogService#saveAsync} 异步方法，异步实现内部兜住全部异常并打印完整堆栈。</li>
 * </ol>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    /** 未登录操作人名称。 */
    private static final String ANONYMOUS = "匿名";

    /** 异常简要信息最大长度，与字段长度保持一致。 */
    private static final int MAX_ERROR_LENGTH = 1000;

    /** 请求 URL 最大长度，与 sys_operation_log.request_url 字段长度保持一致。 */
    private static final int MAX_URL_LENGTH = 512;

    private final SysOperationLogService operationLogService;
    private final IpUtil ipUtil;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long startNanos = System.nanoTime();
        Object result = null;
        Throwable businessException = null;

        // 1) 业务方法必须照常执行；这里只捕获，不在本层处理。
        try {
            result = joinPoint.proceed();
        } catch (Throwable t) {
            businessException = t;
        }

        // 2) 审计是旁路逻辑：先落库，失败也只记日志，不能影响业务。
        try {
            saveLog(joinPoint, operationLog, startNanos, businessException);
        } catch (Throwable t) {
            log.error("记录操作审计日志失败，已忽略以免影响业务: module={}, action={}",
                    operationLog.module(), operationLog.action(), t);
        }

        // 3) 业务异常原样抛出（由容器按原异常处理），不包装、不吞掉。
        if (businessException != null) {
            throw businessException;
        }
        return result;
    }

    private void saveLog(ProceedingJoinPoint joinPoint, OperationLog annotation,
                         long startNanos, Throwable businessException) {
        Method method = resolveMethod(joinPoint);
        Operator operator = currentOperator();

        SysOperationLog entity = SysOperationLog.builder()
                .module(firstNonBlank(annotation.module(), defaultModule(joinPoint)))
                .action(firstNonBlank(annotation.action(), method == null ? "" : method.getName()))
                .description(annotation.description() == null ? "" : annotation.description())
                .operatorId(operator.id())
                .operatorName(operator.name())
                .requestMethod(requestMethod())
                .requestUrl(requestUrl())
                .ip(ipUtil.getIp())
                .params(annotation.recordParams() ? maskParams(joinPoint, method) : null)
                .costMs((System.nanoTime() - startNanos) / 1_000_000L)
                .status(businessException == null ? 1 : 0)
                .errorInfo(businessException == null ? null : briefError(businessException))
                .operationTime(LocalDateTime.now())
                .build();

        operationLogService.saveAsync(entity);
    }

    /** 解析被拦截的方法签名，失败时返回 null（审计不能因此中断）。 */
    private Method resolveMethod(ProceedingJoinPoint joinPoint) {
        try {
            if (joinPoint.getSignature() instanceof org.aspectj.lang.reflect.MethodSignature signature) {
                return signature.getMethod();
            }
        } catch (Exception ignored) {
            // ignore
        }
        return null;
    }

    /** 参数脱敏：顶层参数名命中敏感词时整体掩码，对象内部字段递归掩码。 */
    private String maskParams(ProceedingJoinPoint joinPoint, Method method) {
        String[] paramNames = null;
        try {
            if (method != null) {
                Parameter[] parameters = method.getParameters();
                paramNames = new String[parameters.length];
                for (int i = 0; i < parameters.length; i++) {
                    paramNames[i] = parameters[i].getName();
                }
            }
        } catch (Exception ignored) {
            paramNames = null;
        }
        return SensitiveDataMasker.maskArgs(joinPoint.getArgs(), paramNames);
    }

    /** 当前操作人：未登录或取会话失败时统一记为“匿名”。 */
    private Operator currentOperator() {
        try {
            if (!StpUtil.isLogin()) {
                return new Operator(null, ANONYMOUS);
            }
        } catch (Exception e) {
            return new Operator(null, ANONYMOUS);
        }

        UUID id = null;
        try {
            id = SaTokenUtils.getLoginIdAsUuid();
        } catch (Exception ignored) {
            // ignore
        }

        try {
            LoginAccount account = SaTokenUtils.getLoginAccount();
            if (account != null) {
                String name = firstNonBlank(account.getNickname(), account.getLoginName());
                if (name != null && !name.isBlank()) {
                    UUID accountId = account.getId() != null ? account.getId() : id;
                    return new Operator(accountId, name);
                }
            }
        } catch (Exception ignored) {
            // ignore
        }

        if (id != null) {
            return new Operator(id, id.toString());
        }
        return new Operator(null, ANONYMOUS);
    }

    private String requestMethod() {
        try {
            HttpServletRequest request = ipUtil.getRequest();
            return request == null ? "" : String.valueOf(request.getMethod());
        } catch (Exception e) {
            return "";
        }
    }

    private String requestUrl() {
        try {
            HttpServletRequest request = ipUtil.getRequest();
            if (request == null) {
                return "";
            }
            String url = request.getRequestURI();
            String query = request.getQueryString();
            if (query == null || query.isBlank()) {
                return url;
            }
            String masked = url + "?" + maskQueryString(query);
            return masked.length() <= MAX_URL_LENGTH ? masked : masked.substring(0, MAX_URL_LENGTH);
        } catch (Exception e) {
            return "";
        }
    }

    /** 对 URL 查询串逐个参数脱敏，避免 token/password/code 等敏感值落入审计表。 */
    private static String maskQueryString(String query) {
        StringBuilder result = new StringBuilder();
        for (String pair : query.split("&")) {
            if (result.length() > 0) {
                result.append('&');
            }
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? pair.substring(0, eq) : pair;
            String value = eq >= 0 ? pair.substring(eq + 1) : "";
            result.append(key).append('=').append(SensitiveDataMasker.isSensitiveKey(key)
                    ? SensitiveDataMasker.MASK : value);
        }
        return result.toString();
    }

    private static String defaultModule(ProceedingJoinPoint joinPoint) {
        try {
            String typeName = joinPoint.getSignature().getDeclaringTypeName();
            int dot = typeName.lastIndexOf('.');
            String simple = dot >= 0 ? typeName.substring(dot + 1) : typeName;
            return simple.endsWith("Controller")
                    ? simple.substring(0, simple.length() - "Controller".length()) : simple;
        } catch (Exception e) {
            return "";
        }
    }

    private static String briefError(Throwable throwable) {
        String message = throwable.getClass().getSimpleName()
                + ": " + (throwable.getMessage() == null ? "" : throwable.getMessage());
        return message.length() <= MAX_ERROR_LENGTH ? message : message.substring(0, MAX_ERROR_LENGTH);
    }

    private static String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    /** 操作人快照，避免重复读取会话。 */
    private record Operator(UUID id, String name) {
    }
}
