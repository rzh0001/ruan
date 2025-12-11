package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.SysAccount;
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
    private final SysAccount sysAccount;

    public ActivateEvent(Object source, SysAccount sysAccount) {
        super(source);
        this.sysAccount = sysAccount;
    }
}
