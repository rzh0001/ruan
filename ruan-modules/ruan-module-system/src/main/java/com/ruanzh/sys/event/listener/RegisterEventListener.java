package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.util.DateTimeFormatterUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * RegisterEventListener 账户注册事件监听类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class RegisterEventListener implements ApplicationListener<RegisterEvent> {

    @Resource
    private EmailService emailService;
    @Resource
    private AppProperties appProperties;

    @Async
    @Override
    public void onApplicationEvent(@NonNull RegisterEvent event) {
        try {
            log.debug("RegisterEventListener found event: {}", event);
            SysAccount sysAccount = event.getSysAccount();

            // 没有激活 token 时跳过（AuthServiceImpl.register 直接激活，不发邮件）
            if (sysAccount.getActivationToken() == null) {
                log.warn("激活 token 为空，跳过发送激活邮件. accountId={}", sysAccount.getId());
                return;
            }

            String url = appProperties.getHost().concat("/api/auth/activate/").concat(sysAccount.getActivationToken());

            Map<String, Object> data = new HashMap<>();
            data.put("nickname", sysAccount.getNickname());
            data.put("accountName", sysAccount.getLoginName());
            data.put("activationUrl", url);
            data.put("expireDate", DateTimeFormatterUtil.formatDefault(sysAccount.getActivationExpired()));

            emailService.sendTemplateEmail(sysAccount.getEmail(), "激活账户", "templates/email/activation.html", data);
        } catch (Exception e) {
            log.error("注册事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
    }

    @Override
    public boolean supportsAsyncExecution() {
        return ApplicationListener.super.supportsAsyncExecution();
    }
}
