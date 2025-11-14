package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.Account;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * RegisterEvent 账户注册事件
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public class RegisterEvent extends ApplicationEvent {

    private final Account account;

    public RegisterEvent(Object source, Account account) {
        super(source);
        this.account = account;
    }
}
