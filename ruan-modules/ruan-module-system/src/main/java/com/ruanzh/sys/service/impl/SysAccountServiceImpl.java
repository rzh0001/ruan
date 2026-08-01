package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.PasswordUtil;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

/**
 * 账户 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysAccountServiceImpl extends BaseServiceImpl<SysAccountMapper, SysAccount> implements SysAccountService {

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public SysAccount createCheck(SysAccount entity) {
        log.debug("执行创建前检查: {}", entity);

        // 密码加密：确保传入的密码是明文，存库前 bcrypt 加密
        if (entity.getPassword() != null && !entity.getPassword().startsWith("$2a$") && !entity.getPassword().startsWith("$2b$")) {
            entity.setPassword(PasswordUtil.encryptPassword(entity.getPassword()));
        }

        return entity;
    }

}
