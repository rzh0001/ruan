package com.ruanzh.sys.service;

import com.ruanzh.sys.entity.Account;

/**
 * AuthService 授权服务
 *
 * @author ruanzh
 * @since 1.0
 */
public interface AuthService {
    boolean register(Account Account);

    void login();

    boolean activate(String token);
}
