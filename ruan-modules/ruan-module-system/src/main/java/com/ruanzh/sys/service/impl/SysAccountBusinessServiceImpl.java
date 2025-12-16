package com.ruanzh.sys.service.impl;

import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountBusinessService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 系统账户业务逻辑服务实现类
 * 
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysAccountBusinessServiceImpl implements SysAccountBusinessService {

    @Override
    public boolean isDeptLeader(SysAccount account) {
        return Integer.valueOf(1).equals(account.getIsDeptLeader());
    }

    @Override
    public void setAsDeptLeader(SysAccount account) {
        account.setIsDeptLeader(1);
    }

    @Override
    public void removeFromDeptLeader(SysAccount account) {
        account.setIsDeptLeader(0);
    }

    @Override
    public DataScopeEnum getDataScopeEnum(SysAccount account) {
        return DataScopeEnum.valueOf(account.getDataScope());
    }

    @Override
    public void setDataScopeEnum(SysAccount account, DataScopeEnum dataScopeEnum) {
        account.setDataScope(dataScopeEnum != null ? dataScopeEnum.getValue() : null);
    }

    @Override
    public boolean isActivated(SysAccount account) {
        return account.getActivationDate() != null;
    }

    @Override
    public boolean isActivationExpired(SysAccount account) {
        return account.getActivationExpired() != null && 
               account.getActivationExpired().isBefore(LocalDateTime.now());
    }
}