package com.ruanzh.sys.event;

import com.ruanzh.sys.entity.SysAccount;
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

    private final SysAccount sysAccount;

    public RegisterEvent(Object source, SysAccount sysAccount) {
        super(source);
        this.sysAccount = sysAccount;
    }
}
