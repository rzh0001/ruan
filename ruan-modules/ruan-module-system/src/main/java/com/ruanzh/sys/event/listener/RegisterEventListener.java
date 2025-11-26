package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.util.DateTimeFormatterUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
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

    @Override
    public void onApplicationEvent(@NonNull RegisterEvent event) {
        log.debug("RegisterEventListener found event: {}", event);
        Account account = event.getAccount();
        String url = appProperties.getHost().concat("/api/account/activate/").concat(account.getActivationToken());

        Map<String, Object> data = new HashMap<>();
        data.put("nickname", account.getNickname());
        data.put("accountName", account.getLoginName());
        data.put("activationUrl", url);
        data.put("expireDate", DateTimeFormatterUtil.formatDefault(account.getActivationExpired()));

        emailService.sendTemplateEmail(account.getEmail(), "激活账户", "templates/email/activation.html", data);
    }

    @Override
    public boolean supportsAsyncExecution() {
        return ApplicationListener.super.supportsAsyncExecution();
    }
}
