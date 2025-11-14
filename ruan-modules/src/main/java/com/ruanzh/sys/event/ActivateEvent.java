package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.Account;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * ActivateEvent 账户激活事件
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public class ActivateEvent extends ApplicationEvent {
    private final Account account;

    public ActivateEvent(Object source, Account account) {
        super(source);
        this.account = account;
    }
}
