package com.ruanzh.sys.service;

import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.dto.LoginRes;

/**
 * AuthService 授权服务
 *
 * @author ruanzh
 * @since 1.0
 */
public interface AuthService {
    boolean register(Account Account);

    LoginRes login(Account account);

    boolean activate(String token);

    LoginRes loginByEmail(Account account);
}
