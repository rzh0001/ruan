package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.service.AccountService;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.ruanzh.sys.AccountConstant.STATUS_BLOCKED;
import static com.ruanzh.sys.entity.table.AccountTableDef.ACCOUNT;

/**
 * 用户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account> implements AccountService {

    private final AccountMapper accountMapper;

    public AccountServiceImpl(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    @Override
    public boolean save(Account entity) {
        // 安全检查
        Optional<Account> byLoginName = findByLoginName(entity.getLoginName());
        if (byLoginName.isPresent()) {
            throw new BusinessException("Login Name Duplicate");
        }

        return super.save(entity);
    }

    @Override
    public Optional<Account> findByLoginName(String loginName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .from(ACCOUNT)
                                                .where(ACCOUNT.LOGIN_NAME.eq(loginName))
                ;
        Account account = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .from(ACCOUNT)
                                                .where(ACCOUNT.EMAIL.eq(email))
                ;
        Account account = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }

    @Override
    public Optional<Account> findByActivationToken(String token) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .from(ACCOUNT)
                                                .where(ACCOUNT.ACTIVATION_TOKEN.eq(token))
                ;
        Account account = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }

    @Override
    public void blockAccount(Long id) {
        updateChain().set(ACCOUNT.STATUS, STATUS_BLOCKED)
                     .where(ACCOUNT.ID.eq(id)).update()
        ;
    }
}
