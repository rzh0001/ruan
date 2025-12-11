package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysAccount;

import java.util.Optional;

/**
 * 用户表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysAccountService extends IService<SysAccount> {

    Optional<SysAccount> findByLoginName(String loginName);

    Optional<SysAccount> findByEmail(String email);

    Optional<SysAccount> findByActivationToken(String token);

    void blockAccount(Long id);
}
