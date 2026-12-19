package com.ruanzh.sys.event.listener;

import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 账户激活事件监听器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class ActivateEventListener implements ApplicationListener<ActivateEvent> {

    @Resource
    private EmailService emailService;

    @Resource
    private AppProperties appProperties;

    @Resource
    private RandomUtils randomUtil;

    @Async
    @Override
    public void onApplicationEvent(@NonNull ActivateEvent event) {
        try {
            log.debug("Activate event: {}", event);
            SysAccount sysAccount = event.getSysAccount();

            Map<String, Object> data = new HashMap<>();
            data.put("nickname", sysAccount.getNickname());
            data.put("loginName", sysAccount.getLoginName());
            data.put("password", "请使用注册时的密码登录");
            // 登录入口链接指向前端 origin（app.frontend-url），不是后端 API 地址 app.host。
            // 模板 welcome.html 使用的占位符名是 loginUrl（历史字段名 loginUrls 与模板不一致，已对齐）
            String frontendUrl = appProperties.getFrontendUrlNoTrailingSlash();
            if (frontendUrl == null || frontendUrl.isBlank()) {
                log.warn("app.frontend-url 未配置，跳过发送激活成功邮件. accountId={}", sysAccount.getId());
                return;
            }
            data.put("loginUrl", frontendUrl);

            emailService.sendTemplateEmail(sysAccount.getEmail(), "激活成功", "templates/email/welcome.html", data);
        } catch (Exception e) {
            log.error("激活事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
    }

    @Override
    public boolean supportsAsyncExecution() {
        return ApplicationListener.super.supportsAsyncExecution();
    }
}
