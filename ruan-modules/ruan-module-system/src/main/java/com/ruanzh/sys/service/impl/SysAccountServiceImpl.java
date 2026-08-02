package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class SysAccountServiceImpl extends BaseServiceImpl<SysAccountMapper, SysAccount> implements SysAccountService {

    private final PasswordPolicyService passwordPolicyService;

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     */
    @Override
    public SysAccount createCheck(SysAccount entity) {
        log.debug("执行创建前检查: {}", entity);

        // 密码加密：确保传入的密码是明文，先校验强度再 bcrypt 加密
        if (entity.getPassword() != null && !entity.getPassword().startsWith("$2a$") && !entity.getPassword().startsWith("$2b$")) {
            // 仅管理员建号时传入明文才做强度校验；已哈希（导入等）跳过
            passwordPolicyService.validatePassword(entity.getPassword());
            entity.setPassword(PasswordUtil.encryptPassword(entity.getPassword()));
        }

        return entity;
    }

}
