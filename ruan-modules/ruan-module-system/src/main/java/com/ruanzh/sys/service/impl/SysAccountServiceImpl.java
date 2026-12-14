package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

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
    private final SysRoleMapper sysRoleMapper;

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

    /** 禁止删除当前登录账户或拥有 admin 角色的超级管理员。 */
    @Override
    public SysAccount deleteCheck(Serializable id) {
        SysAccount account = super.deleteCheck(id);
        assertDeletable(account);
        return account;
    }

    /** 批量删除走独立的 batchDeleteCheck，必须同样拦截受保护账户。 */
    @Override
    public List<SysAccount> batchDeleteCheck(List<? extends Serializable> ids) {
        List<SysAccount> accounts = super.batchDeleteCheck(ids);
        accounts.forEach(this::assertDeletable);
        return accounts;
    }

    private void assertDeletable(SysAccount account) {
        UUID loginId = SaTokenUtils.getLoginIdAsUuid();
        if (loginId != null && loginId.equals(account.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能删除当前登录账户");
        }
        List<SysRole> roles = sysRoleMapper.selectRolesByAccountId(account.getId());
        if (roles != null && roles.stream().anyMatch(role -> "admin".equalsIgnoreCase(role.getRoleCode()))) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能删除超级管理员账户");
        }
    }

}
