package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryChain;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.dao.LoginLogMapper;
import com.ruanzh.sys.entity.LoginLog;
import com.ruanzh.sys.service.LoginLogService;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruanzh.sys.entity.table.LoginLogTableDef.LOGIN_LOG;

/**
 * 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class LoginLogServiceImpl extends ServiceImpl<LoginLogMapper, LoginLog> implements LoginLogService {

    /**
     * 根据账号ID查询列表
     */
    @Override
    public List<LoginLog> listByAccountId(Long accountId,
                                          Integer limit) {
        QueryChain<LoginLog> chain = queryChain().select(LOGIN_LOG.ALL_COLUMNS)
                                                 .from(LOGIN_LOG)
                                                 .where(LOGIN_LOG.ACCOUNT_ID.eq(accountId))
                                                 .orderBy(LOGIN_LOG.LOGIN_TIME.desc())
                                                 .limit(limit)
                ;

        return chain.list();
    }
}
