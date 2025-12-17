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

    @Override
    public void onApplicationEvent(@NonNull ActivateEvent event) {
        log.debug("Activate event: {}", event);
        SysAccount sysAccount = event.getSysAccount();
        
        // 注释掉随机密码生成，保持用户注册时的密码
        // String password = randomUtil.randomString(8);
        // String pw_hash = PasswordUtil.encryptPassword(password);
        // UpdateChain.of(SysAccount.class)
        //            .set(SysAccount::getPassword, pw_hash)
        //            .where(SysAccount::getId).eq(sysAccount.getId())
        //            .update();

        Map<String, Object> data = new HashMap<>();
        data.put("nickname", sysAccount.getNickname());
        data.put("loginName", sysAccount.getLoginName());
        data.put("password", "请使用注册时的密码登录"); // 提示用户使用注册时的密码
        data.put("loginUrls", appProperties.getHost());

        emailService.sendTemplateEmail(sysAccount.getEmail(), "激活成功", "templates/email/welcome.html", data);
    }

    @Override
    public boolean supportsAsyncExecution() {
        return ApplicationListener.super.supportsAsyncExecution();
    }
}
