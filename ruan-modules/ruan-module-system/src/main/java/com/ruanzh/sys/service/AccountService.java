package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.Account;

import java.util.Optional;

/**
 * 用户表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface AccountService extends IService<Account> {

    Optional<Account> findByLoginName(String loginName);

    Optional<Account> findByEmail(String email);

    Optional<Account> findByActivationToken(String token);

    void blockAccount(Long id);
}
