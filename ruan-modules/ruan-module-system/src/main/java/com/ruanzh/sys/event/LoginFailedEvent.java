package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.SysAccount;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 登录成功事件
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public class LoginFailedEvent extends ApplicationEvent {
    private final SysAccount sysAccount;
    private final String ip;
    /** 本次失败是否触发了账号锁定（锁定的同步生效在 AuthServiceImpl，事件只用于异步审计/通知） */
    private final boolean accountLocked;
    /** 账号锁定时长（秒），未锁定时为 0 */
    private final long lockSeconds;

    public LoginFailedEvent(Object source,
                            SysAccount sysAccount,
                            String ip) {
        this(source, sysAccount, ip, false, 0);
    }

    public LoginFailedEvent(Object source,
                            SysAccount sysAccount,
                            String ip,
                            boolean accountLocked,
                            long lockSeconds) {
        super(source);
        this.sysAccount = sysAccount;
        this.ip = ip;
        this.accountLocked = accountLocked;
        this.lockSeconds = lockSeconds;
    }
}
