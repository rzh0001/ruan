package com.ruanzh.sys.service.biz;

import com.ruanzh.message.email.EmailService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * 邮箱验证码服务。
 *
 * <p>验证码存放于 Redis（键 {@code email:code:{email}}），有效期 5 分钟，一次性使用；
 * 发送接口带 60 秒频率限制（基于 {@code setIfAbsent} 原子哨兵键）。Redis 不可用时
 * 发送与校验均直接失败，绝不退化为任何形式的弱校验。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class EmailVerificationCodeService {

    /** 验证码有效期（秒） */
    public static final long CODE_TTL_SECONDS = 300L;
    /** 发送频率限制窗口（秒） */
    public static final long RATE_LIMIT_SECONDS = 60L;

    /** 验证码 Redis 键前缀 */
    private static final String CODE_KEY_PREFIX = "email:code:";
    /** 发送频率限制哨兵键前缀 */
    private static final String RATE_LIMIT_KEY_PREFIX = "email:code:limit:";
    /** 验证码错误次数键前缀 */
    private static final String VERIFY_ATTEMPT_KEY_PREFIX = "email:verify:attempts:";
    /** 单个邮箱最多允许的错误次数，超过后必须重新发送验证码 */
    public static final int MAX_VERIFY_ATTEMPTS = 5;
    /** 单 IP 发送频率窗口（秒） */
    public static final long IP_RATE_LIMIT_SECONDS = 300L;
    /** 单 IP 在窗口内最多发送次数，防御同 IP 批量刷不同邮箱 */
    public static final int MAX_SENDS_PER_IP = 10;
    /** 单 IP 发送计数键前缀 */
    private static final String IP_RATE_LIMIT_KEY_PREFIX = "email:code:ip:";

    private final RedisUtil redisUtil;
    private final EmailService emailService;
    private final SecureRandom secureRandom;
    private final IpUtil ipUtil;

    /**
     * 构造邮箱验证码服务（生产环境使用）。
     */
    @Autowired
    public EmailVerificationCodeService(RedisUtil redisUtil, EmailService emailService, IpUtil ipUtil) {
        this(redisUtil, emailService, new SecureRandom(), ipUtil);
    }

    /** 兼容旧的两参数构造，单元测试可使用。 */
    public EmailVerificationCodeService(RedisUtil redisUtil, EmailService emailService) {
        this(redisUtil, emailService, new SecureRandom(), null);
    }

    /** 便于单元测试注入随机源（无 IP 限流）。 */
    public EmailVerificationCodeService(RedisUtil redisUtil, EmailService emailService, SecureRandom secureRandom) {
        this(redisUtil, emailService, secureRandom, null);
    }

    public EmailVerificationCodeService(RedisUtil redisUtil, EmailService emailService,
                                        SecureRandom secureRandom, IpUtil ipUtil) {
        this.redisUtil = redisUtil;
        this.emailService = emailService;
        this.secureRandom = secureRandom;
        this.ipUtil = ipUtil;
    }

    /**
     * 生成并发送邮箱验证码。
     *
     * <p>60 秒内同一邮箱只允许发送一次；验证码以 6 位数字形式写入 Redis，
     * 有效期 {@link #CODE_TTL_SECONDS} 秒。邮件发送失败时清理已写入的验证码
     * 与频率限制哨兵，避免留下不可用的脏数据。</p>
     *
     * @param email 目标邮箱
     */
    public void sendCode(String email) {
        String target = normalize(email);
        if (target.isEmpty()) {
            throw new BusinessException("邮箱不能为空");
        }
        String rateLimitKey = RATE_LIMIT_KEY_PREFIX + target;
        if (!redisUtil.isAvailable()) {
            throw new BusinessException("验证码服务暂时不可用，请稍后重试");
        }
        // 同 IP 粗粒度限流：防止单个来源批量刷不同邮箱。
        String ipKey = null;
        if (ipUtil != null) {
            String ip = ipUtil.getIp();
            if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
                ipKey = IP_RATE_LIMIT_KEY_PREFIX + ip;
                long sent = redisUtil.increment(ipKey, 1);
                if (sent == 1L) {
                    redisUtil.expire(ipKey, IP_RATE_LIMIT_SECONDS);
                }
                if (sent > MAX_SENDS_PER_IP) {
                    throw new BusinessException("操作过于频繁，请稍后重试");
                }
            }
        }

        // NX 写入哨兵：60 秒内已发过则直接失败
        if (!redisUtil.setIfAbsent(rateLimitKey, "1", RATE_LIMIT_SECONDS)) {
            if (ipKey != null) {
                redisUtil.increment(ipKey, -1);
            }
            throw new BusinessException("发送过于频繁，请 60 秒后重试");
        }

        String code = generateCode();
        String codeKey = CODE_KEY_PREFIX + target;
        try {
            if (!redisUtil.set(codeKey, code, CODE_TTL_SECONDS)) {
                throw new BusinessException("验证码服务暂时不可用，请稍后重试");
            }
            emailService.sendTextEmail(target, "Ruan 后台管理系统 - 邮箱验证码",
                    "您的邮箱验证码是：" + code + "，有效期 5 分钟，请勿泄露。");
        } catch (RuntimeException e) {
            // 写入失败或邮件发送失败时回滚，避免用户被误锁 60 秒或留下脏验证码
            redisUtil.delete(codeKey);
            redisUtil.delete(rateLimitKey);
            throw e;
        }
        log.info("邮箱验证码已发送: email={}", target);
    }

    /**
     * 校验邮箱验证码，一次性使用。
     *
     * <p>使用 {@link MessageDigest#isEqual(byte[], byte[])} 做常量时间比较；
     * 校验通过后立即从 Redis 删除验证码，确保同一个验证码只能成功一次。
     * Redis 不可用、验证码不存在/过期/不一致时统一抛业务异常，调用方不得回退为密码校验。</p>
     *
     * @param email 邮箱
     * @param code  用户提交的验证码
     */
    public void verifyCode(String email, String code) {
        String target = normalize(email);
        if (code == null || code.isBlank()) {
            throw new BusinessException("邮箱或验证码错误");
        }
        String codeKey = CODE_KEY_PREFIX + target;
        String attemptKey = VERIFY_ATTEMPT_KEY_PREFIX + target;
        int attempts = parseAttempts(redisUtil.get(attemptKey));
        if (attempts >= MAX_VERIFY_ATTEMPTS) {
            // 达到上限后强制作废验证码，必须重新发送。
            redisUtil.delete(codeKey);
            redisUtil.delete(attemptKey);
            throw new BusinessException("验证码错误次数过多，请重新发送验证码");
        }

        Object cached = redisUtil.get(codeKey);
        String expected = cached == null ? null : cached.toString();
        if (expected == null || expected.isEmpty()) {
            // 含 Redis 不可用、验证码不存在或已过期
            throw new BusinessException("邮箱或验证码错误");
        }

        boolean matched = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                code.trim().getBytes(StandardCharsets.UTF_8));
        if (!matched) {
            long next = redisUtil.increment(attemptKey, 1);
            if (next == 1L) {
                redisUtil.expire(attemptKey, CODE_TTL_SECONDS);
            }
            throw new BusinessException("邮箱或验证码错误");
        }

        // 一次性：校验成功后立即删除，防止重放；同时清理错误计数。
        redisUtil.delete(codeKey);
        redisUtil.delete(attemptKey);
    }

    private static int parseAttempts(Object value) {
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 生成 6 位数字验证码。
     *
     * @return 6 位数字字符串（高位可为 0）
     */
    String generateCode() {
        int value = secureRandom.nextInt(1_000_000);
        return String.format("%06d", value);
    }

    private static String normalize(String email) {
        // 统一小写，避免大小写变体绕过 60 秒发送频率限制或错误次数限制。
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
