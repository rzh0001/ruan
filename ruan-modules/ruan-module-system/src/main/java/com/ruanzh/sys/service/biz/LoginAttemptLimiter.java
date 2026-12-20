package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 登录爆破防护：按「账号」与「IP」两个维度做 Redis 原子计数限流。
 *
 * <p>原实现由 {@code LoginFailedEventListener} 在 {@code @Async} 线程里统计最近登录日志条数后异步
 * kickout/disable：失败事件不影响本次响应、DB 计数在并发下不原子、且没有 IP 维度，
 * 攻击者可对大量账号各试 5 次并行爆破。现改为在 {@code AuthServiceImpl.doLogin} 中<b>同步</b>执行：
 * 密码错误时用 Redis {@code INCR} 原子计数（首次写入设置窗口过期），达到阈值时通过
 * {@code SET NX} 原子写入锁定标记；登录前先检查锁定标记，命中直接拒绝（不进入密码校验）。</p>
 *
 * <p>配置（sys_config，均可运行时修改，缺省用默认值）：</p>
 * <ul>
 *     <li>{@code security.login.fail.lock.enabled} 总开关（默认 true）</li>
 *     <li>{@code security.login.fail.max.count} 单账号窗口内失败次数阈值（默认 5）</li>
 *     <li>{@code security.login.fail.lock.minutes} 锁定时长分钟（默认 30，账号/IP 共用）</li>
 *     <li>{@code security.login.fail.lock.window} 失败计数窗口分钟（默认 15）</li>
 *     <li>{@code security.login.ip.max.count} 单 IP 窗口内失败次数阈值（默认 20）</li>
 * </ul>
 *
 * <p>Redis 不可用时 {@code increment} 返回 -1、{@code hasKey} 返回 false，计数不会误触发锁定
 * （可用性优先，且登录本身依赖 Redis 会话）；不会出现「Redis 故障把所有人锁死」。</p>
 *
 * <p><b>配置读取的 Redis 故障同样降级：</b>{@link #isEnabled()} 等配置读取经
 * {@code SysConfigServiceImpl.getConfigValue}（{@code @Cacheable(cacheManager = "redisCacheManager",
 * sync = true)}）走 Redis 缓存，Redis 连接断开时会在密码校验之前抛出
 * {@code RedisConnectionFailureException} 导致登录 500。{@link #checkLocked} 与
 * {@link #recordFailure} 外层统一捕获缓存/Redis 异常，按「限流关闭」降级并 warn 日志：
 * 不误锁、不 500，且不影响 Redis 正常时的限流行为。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginAttemptLimiter {

    /** 配置键：总开关 */
    public static final String KEY_LOCK_ENABLED = "security.login.fail.lock.enabled";
    /** 配置键：单账号失败次数阈值 */
    public static final String KEY_MAX_COUNT = "security.login.fail.max.count";
    /** 配置键：锁定分钟 */
    public static final String KEY_LOCK_MINUTES = "security.login.fail.lock.minutes";
    /** 配置键：计数窗口分钟 */
    public static final String KEY_LOCK_WINDOW = "security.login.fail.lock.window";
    /** 配置键：单 IP 失败次数阈值 */
    public static final String KEY_IP_MAX_COUNT = "security.login.ip.max.count";

    /** 单账号失败计数键前缀 */
    public static final String ACCOUNT_FAIL_PREFIX = "login:fail:account:";
    /** 单账号锁定标记键前缀 */
    public static final String ACCOUNT_LOCK_PREFIX = "login:lock:account:";
    /** 单 IP 失败计数键前缀 */
    public static final String IP_FAIL_PREFIX = "login:fail:ip:";
    /** 单 IP 锁定标记键前缀 */
    public static final String IP_LOCK_PREFIX = "login:lock:ip:";

    public static final int DEFAULT_MAX_COUNT = 5;
    public static final int DEFAULT_LOCK_MINUTES = 30;
    public static final int DEFAULT_LOCK_WINDOW_MINUTES = 15;
    public static final int DEFAULT_IP_MAX_COUNT = 20;

    private final RedisUtil redisUtil;
    private final SysConfigService sysConfigService;

    /**
     * 登录前检查：账号或 IP 处于锁定期直接拒绝（同步生效，不进入密码校验，也不再消耗计数）。
     *
     * @param loginName 登录账号（原始输入）
     * @param ip        客户端 IP（可为 null/unknown）
     */
    public void checkLocked(String loginName, String ip) {
        try {
            if (!isEnabled()) {
                return;
            }
            String accountKey = accountKey(loginName);
            if (accountKey != null && redisUtil.hasKey(ACCOUNT_LOCK_PREFIX + accountKey)) {
                throw new BusinessException("登录失败次数过多，请稍后再试");
            }
            String ipKey = ipKey(ip);
            if (ipKey != null && redisUtil.hasKey(IP_LOCK_PREFIX + ipKey)) {
                throw new BusinessException("登录失败次数过多，请稍后再试");
            }
        } catch (BusinessException e) {
            // 锁定命中属于业务拒绝，不能当作 Redis 故障吞掉
            throw e;
        } catch (RuntimeException e) {
            // 配置读取走 redisCacheManager：Redis 断连时抛 RedisConnectionFailureException/CacheException。
            // fail-open：限流检查降级为「未锁定」，不 500、不误锁，继续走正常密码校验。
            log.warn("登录限流配置读取或缓存不可用，降级为限流关闭（checkLocked）: {}", e.getMessage());
        }
    }

    /**
     * 原子记录一次登录失败：账号与 IP 维度分别 {@code INCR} 计数，达阈值时原子写入锁定标记。
     *
     * @param loginName 登录账号
     * @param ip        客户端 IP
     * @return 本次失败是否触发（或已处于）账号锁定 / IP 锁定
     */
    public FailureResult recordFailure(String loginName, String ip) {
        try {
            if (!isEnabled()) {
                return FailureResult.NONE;
            }
            int windowSeconds = Math.max(1, getInt(KEY_LOCK_WINDOW, DEFAULT_LOCK_WINDOW_MINUTES)) * 60;
            int lockSeconds = Math.max(1, getInt(KEY_LOCK_MINUTES, DEFAULT_LOCK_MINUTES)) * 60;
            int maxCount = getInt(KEY_MAX_COUNT, DEFAULT_MAX_COUNT);
            int ipMaxCount = getInt(KEY_IP_MAX_COUNT, DEFAULT_IP_MAX_COUNT);

            boolean accountLocked = false;
            boolean accountNewlyLocked = false;
            String accountKey = accountKey(loginName);
            if (accountKey != null && maxCount > 0) {
                String failKey = ACCOUNT_FAIL_PREFIX + accountKey;
                long count = incrementWithWindow(failKey, windowSeconds);
                if (count >= maxCount) {
                    accountLocked = true;
                    accountNewlyLocked = redisUtil.setIfAbsent(ACCOUNT_LOCK_PREFIX + accountKey, "1", lockSeconds);
                    log.warn("登录失败次数达到阈值，账号已锁定: loginName={}, count={}, lockSeconds={}",
                            accountKey, count, lockSeconds);
                }
            }

            boolean ipLocked = false;
            String ipKey = ipKey(ip);
            if (ipKey != null && ipMaxCount > 0) {
                String failKey = IP_FAIL_PREFIX + ipKey;
                long count = incrementWithWindow(failKey, windowSeconds);
                if (count >= ipMaxCount) {
                    ipLocked = true;
                    boolean newly = redisUtil.setIfAbsent(IP_LOCK_PREFIX + ipKey, "1", lockSeconds);
                    if (newly) {
                        log.warn("登录失败次数达到阈值，IP 已限制: ip={}, count={}, lockSeconds={}",
                                ipKey, count, lockSeconds);
                    }
                }
            }
            return new FailureResult(accountLocked, accountNewlyLocked, ipLocked, accountLocked ? lockSeconds : 0);
        } catch (RuntimeException e) {
            // 配置读取（redisCacheManager）或计数操作因 Redis 故障抛异常：fail-open 返回未锁定，
            // 不中断本次登录流程（否则密码错误直接 500，而不是正常的「密码错误」提示）。
            log.warn("登录限流配置读取或缓存不可用，降级为限流关闭（recordFailure）: {}", e.getMessage());
            return FailureResult.NONE;
        }
    }

    /** 登录成功后清除该账号的失败计数（不影响 IP 计数，避免攻击者用一次成功登录重置 IP 累计）。 */
    public void clearAccountFailures(String loginName) {
        String key = accountKey(loginName);
        if (key == null) {
            return;
        }
        try {
            redisUtil.delete(ACCOUNT_FAIL_PREFIX + key);
        } catch (RuntimeException e) {
            // 清除失败计数是旁路操作：Redis 故障时不能让已通过密码校验的登录变 500
            log.warn("清除登录失败计数时 Redis 不可用，已忽略: loginName={}, {}", key, e.getMessage());
        }
    }

    /**
     * 原子自增：INCR 与「首次创建时设置窗口过期」在 Redis 同一个 Lua 脚本内完成。
     * <p>不能拆成 INCR + EXPIRE 两条命令：两者之间失败/进程异常时键会永不过期，
     * 失败计数只增不减最终把账号永久锁死。</p>
     */
    private long incrementWithWindow(String key, int windowSeconds) {
        return redisUtil.incrementWithExpire(key, 1, windowSeconds);
    }

    public boolean isEnabled() {
        return getBool(KEY_LOCK_ENABLED, true);
    }

    private String accountKey(String loginName) {
        if (loginName == null || loginName.isBlank()) {
            return null;
        }
        return loginName.trim().toLowerCase(Locale.ROOT);
    }

    private String ipKey(String ip) {
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            return null;
        }
        return ip.trim();
    }

    private int getInt(String key, int defaultValue) {
        String value = sysConfigService.getConfigValue(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value == null ? "" : value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private boolean getBool(String key, boolean defaultValue) {
        String value = sysConfigService.getConfigValue(key, defaultValue ? "true" : "false");
        value = value == null ? "" : value.trim();
        if ("true".equalsIgnoreCase(value) || "1".equals(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value) || "0".equals(value)) {
            return false;
        }
        return defaultValue;
    }

    /**
     * 记录一次失败后的限流结果。
     *
     * @param accountLocked      账号是否已达锁定条件
     * @param accountNewlyLocked 本次是否首次写入账号锁定标记（用于只发一次封禁邮件）
     * @param ipLocked           IP 是否已达锁定条件
     * @param lockSeconds        账号锁定时长（秒）
     */
    public record FailureResult(boolean accountLocked, boolean accountNewlyLocked,
                                boolean ipLocked, long lockSeconds) {
        public static final FailureResult NONE = new FailureResult(false, false, false, 0);
    }
}
