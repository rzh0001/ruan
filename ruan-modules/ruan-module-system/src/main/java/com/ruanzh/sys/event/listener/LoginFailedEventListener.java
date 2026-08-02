package com.ruanzh.sys.event.listener;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.sys.service.SysLoginLogService;
import com.ruanzh.util.DateTimeFormatterUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录失败事件监听器
 *
 * 计数方式：从 sys_config 读取 security.login.fail.* 配置：
 *   - security.login.fail.max.count     密码错误达到该次数触发锁定（默认 5）
 *   - security.login.fail.lock.minutes  锁定持续分钟（默认 30）
 *   - security.login.fail.lock.window   计数时间窗口（分钟，默认 15），仅统计窗口内的失败
 *   - security.login.fail.lock.enabled  总开关（默认 true）；false 时仅记录日志，不锁定
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginFailedEventListener implements ApplicationListener<LoginFailedEvent> {

    private static final String KEY_MAX_COUNT = "security.login.fail.max.count";
    private static final String KEY_LOCK_MINUTES = "security.login.fail.lock.minutes";
    private static final String KEY_LOCK_WINDOW = "security.login.fail.lock.window";
    private static final String KEY_LOCK_ENABLED = "security.login.fail.lock.enabled";

    private final SysLoginLogService sysLoginLogService;
    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final EmailService emailService;
    private final AppProperties appProperties;
    private final SysConfigService sysConfigService;

    @Override
    public void onApplicationEvent(@NonNull LoginFailedEvent event) {
        try {
            log.debug("login failed event:{}", event);
            SysAccount sysAccount = event.getSysAccount();
            // 记录登录日志
            SysLoginLog sysLoginLog = new SysLoginLog();
            sysLoginLog.setLoginIp(event.getIp())
                       .setAccountId(sysAccount.getId())
                       .setLoginName(sysAccount.getLoginName())
                       .setLoginTime(LocalDateTime.now())
                       .setStatus(0);
            sysLoginLogService.save(sysLoginLog);

            // 读取配置（均为运行时可变）
            boolean lockEnabled = getBool(KEY_LOCK_ENABLED, true);
            int maxFailCount = getInt(KEY_MAX_COUNT, 5);
            int lockMinutes = getInt(KEY_LOCK_MINUTES, 30);
            int lockWindowMinutes = getInt(KEY_LOCK_WINDOW, 15);

            if (!lockEnabled || maxFailCount <= 0) {
                // 配置为关闭或次数无效时，仅记录日志，不计数不锁定
                return;
            }

            // 统计最近 window 分钟内的失败次数（基于登录日志，限制拉取条数防全量加载）
            List<SysLoginLog> sysLoginLogs = sysLoginLogService.listByAccountId(sysAccount.getId(), maxFailCount * 2);
            int count = 0;
            LocalDateTime windowStart = LocalDateTime.now().minusMinutes(lockWindowMinutes);
            for (SysLoginLog logItem : sysLoginLogs) {
                if (logItem.getStatus() == 0 && logItem.getLoginTime() != null
                        && logItem.getLoginTime().isAfter(windowStart)) {
                    count += 1;
                }
            }
            log.debug("account: {} login failed count:{}", sysAccount.getId(), count);
            if (count >= maxFailCount) {
                log.info("account blocked:{}", sysAccount.getId());

                // 先踢下线，再封禁
                StpUtil.kickout(sysAccount.getId());
                StpUtil.disable(sysAccount.getId(), lockMinutes * 60L);

                // 发送封禁邮件
                Map<String, Object> data = new HashMap<>();
                data.put("nickname", sysAccount.getNickname());
                String loginName = (sysAccount.getLoginName() != null && !sysAccount.getLoginName().isEmpty())
                        ? sysAccount.getLoginName() : sysAccount.getEmail();
                data.put("loginName", loginName);
                data.put("ban_reason", "登录失败次数超限: ".concat(String.valueOf(maxFailCount)));
                data.put("ban_time", lockMinutes);
                data.put("unban_time", DateTimeFormatterUtil.formatDefault(LocalDateTime.now().plusMinutes(lockMinutes)));
                data.put("unban_link", appProperties.getHost());
                data.put("support", appProperties.getSupport());
                data.put("company_name", appProperties.getCompany());
                data.put("currentYear", LocalDateTime.now().getYear());

                emailService.sendTemplateEmail(sysAccount.getEmail(), "账户已被封禁", "templates/email/block.html", data);
                log.info("email sent:{}", sysAccount.getEmail());
            }

        } catch (Exception e) {
            log.error("登录失败事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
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

}
