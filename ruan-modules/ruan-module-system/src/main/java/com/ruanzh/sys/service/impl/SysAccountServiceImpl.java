package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.ruanzh.sys.SysAccountConstant.STATUS_BLOCKED;
import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 用户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysAccountServiceImpl extends ServiceImpl<AccountMapper, SysAccount> implements SysAccountService {

    private final AccountMapper accountMapper;

    public SysAccountServiceImpl(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    @Override
    public boolean save(SysAccount entity) {
        // 安全检查
        Optional<SysAccount> byLoginName = findByLoginName(entity.getLoginName());
        if (byLoginName.isPresent()) {
            throw new BusinessException("Login Name Duplicate");
        }

        return super.save(entity);
    }

    @Override
    public Optional<SysAccount> findByLoginName(String loginName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public Optional<SysAccount> findByEmail(String email) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.EMAIL.eq(email));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public Optional<SysAccount> findByActivationToken(String token) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.ACTIVATION_TOKEN.eq(token));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public void blockAccount(Long id) {
        updateChain().set(SYS_ACCOUNT.STATUS, STATUS_BLOCKED)
                     .where(SYS_ACCOUNT.ID.eq(id)).update()
        ;
    }
}
