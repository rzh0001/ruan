package com.ruanzh.sys.event.listener;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.event.LoginEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.SysLoginLogService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 登录成功事件监听器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class LoginEventListener implements ApplicationListener<LoginEvent> {

    @Resource
    private SysLoginLogService sysLoginLogService;

    @Resource
    private SysAccountService sysAccountService;
    
    @Resource
    private SysAccountBizService sysAccountBizService;

    @Async
    @Override
    public void onApplicationEvent(@NonNull LoginEvent event) {
        try {
            log.debug("login event: {}", event);

            SysAccount sysAccount = event.getSysAccount();
            // 记录登录日志
            SysLoginLog sysLoginLog = new SysLoginLog();
            sysLoginLog.setLoginIp(event.getIp())
                       .setAccountId(sysAccount.getId())
                       .setLoginName(sysAccount.getLoginName())
                       .setLoginTime(LocalDateTime.now())
                       .setStatus(1)
            ;
            sysLoginLogService.save(sysLoginLog);

            // 重置密码错误次数
            // 目前账户表没有设计字段, 先用最近几次的登录日志来判断
        } catch (Exception e) {
            log.error("登录事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
    }
}
