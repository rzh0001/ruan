package com.ruanzh.sys.service;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginRes;

/**
 * AuthService 授权服务
 *
 * @author ruanzh
 * @since 1.0
 */
public interface AuthService {
    boolean register(SysAccount SysAccount);

    LoginRes login(SysAccount sysAccount);

    boolean activate(String token);

    LoginRes loginByEmail(SysAccount sysAccount);
}
