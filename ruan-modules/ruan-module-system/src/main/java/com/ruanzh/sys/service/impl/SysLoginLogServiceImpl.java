package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryChain;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.dao.LoginLogMapper;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.service.SysLoginLogService;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruanzh.sys.entity.table.SysLoginLogTableDef.SYS_LOGIN_LOG;


/**
 * 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysLoginLogServiceImpl extends ServiceImpl<LoginLogMapper, SysLoginLog> implements SysLoginLogService {

    /**
     * 根据账号ID查询列表
     */
    @Override
    public List<SysLoginLog> listByAccountId(Long accountId,
                                             Integer limit) {
        QueryChain<SysLoginLog> chain = queryChain().select(SYS_LOGIN_LOG.ALL_COLUMNS)
                                                    .where(SYS_LOGIN_LOG.ACCOUNT_ID.eq(accountId))
                                                    .orderBy(SYS_LOGIN_LOG.LOGIN_TIME.desc())
                                                    .limit(limit)
                ;

        return chain.list();
    }
}
