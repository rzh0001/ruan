package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.Account;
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
    private final Account account;
    private final String ip;

    public LoginFailedEvent(Object source,
                            Account account,
                            String ip) {
        super(source);
        this.account = account;
        this.ip = ip;
    }
}
