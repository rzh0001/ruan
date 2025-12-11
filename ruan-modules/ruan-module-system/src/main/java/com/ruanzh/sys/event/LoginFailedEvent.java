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

    public LoginFailedEvent(Object source,
                            SysAccount sysAccount,
                            String ip) {
        super(source);
        this.sysAccount = sysAccount;
        this.ip = ip;
    }
}
