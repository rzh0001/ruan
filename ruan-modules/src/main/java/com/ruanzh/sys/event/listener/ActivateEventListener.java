package com.ruanzh.sys.event.listener;

import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

import static com.ruanzh.sys.entity.table.AccountTableDef.ACCOUNT;

/**
 * ActivateEventListener 账户激活事件监听器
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
    private RandomUtil randomUtil;

    @Override
    public void onApplicationEvent(@NonNull ActivateEvent event) {
        log.debug("ActivateEventListener found event: {}", event);
        Account account = event.getAccount();
        // 生成随机密码
        String password = randomUtil.randomString(8);
        String pw_hash = PasswordUtil.encryptPassword(password);

        UpdateChain.of(Account.class)
                   .from(ACCOUNT)
                   .set(Account::getPassword, pw_hash)
                   .where(Account::getId).eq(account.getId())
                   .update();

        Map<String, Object> data = new HashMap<>();
        data.put("nickname", account.getNickname());
        data.put("loginName", account.getLoginName());
        data.put("password", password);
        data.put("loginUrls", appProperties.getHost());

        emailService.sendTemplateEmail(account.getEmail(), "激活成功", "templates/email/welcome.html", data);
    }

    @Override
    public boolean supportsAsyncExecution() {
        return ApplicationListener.super.supportsAsyncExecution();
    }
}
