package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 系统账户业务服务
 * 处理复杂的账户业务逻辑
 * 
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class SysAccountBizService {
    
    private final SysAccountService sysAccountService;
    
    /**
     * 根据登录名查找账户
     * @param loginName 登录名
     * @return 账户信息
     */
    public Optional<SysAccount> findByLoginName(String loginName) {
        if (loginName == null || loginName.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 根据邮箱查找账户
     * @param email 邮箱地址
     * @return 账户信息
     */
    public Optional<SysAccount> findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.EMAIL.eq(email.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 根据激活令牌查找账户
     * @param activationToken 激活令牌
     * @return 账户信息
     */
    public Optional<SysAccount> findByActivationToken(String activationToken) {
        if (activationToken == null || activationToken.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.ACTIVATION_TOKEN.eq(activationToken.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 检查登录名是否已存在
     * @param loginName 登录名
     * @return true if 存在
     */
    public boolean existsByLoginName(String loginName) {
        return findByLoginName(loginName).isPresent();
    }
    
    /**
     * 检查邮箱是否已存在
     * @param email 邮箱地址
     * @return true if 存在
     */
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }
    
    /**
     * 检查账户激活链接是否过期
     * @param account 账户实体
     * @return true if 过期
     */
    public boolean isActivationExpired(SysAccount account) {
        return account.getActivationExpired() != null && 
               account.getActivationExpired().isBefore(java.time.LocalDateTime.now());
    }
    
    /**
     * 验证账户状态是否有效
     * @param account 账户实体
     * @return true if 有效
     */
    public boolean isAccountValid(SysAccount account) {
        if (account == null) {
            return false;
        }
        
        // 检查账户状态（假设1为激活状态）
        return account.getStatus() != null && account.getStatus() == 1;
    }
    
    /**
     * 获取用户可访问的部门ID列表
     * 这是一个复杂的业务逻辑，涉及数据权限计算
     * @param userId 用户ID
     * @return 部门ID列表
     */
    public java.util.List<Long> getUserAccessibleDeptIds(Long userId) {
        // TODO: 实现复杂的数据权限逻辑
        // 这里应该根据用户的角色和权限配置来计算可访问的部门
        log.debug("计算用户可访问部门: userId={}", userId);
        
        // 临时实现，返回空列表
        return java.util.Collections.emptyList();
    }
    
    /**
     * 清除用户权限缓存
     * @param userId 用户ID
     */
    public void clearUserPermissionCache(Long userId) {
        // TODO: 实现权限缓存清除逻辑
        log.debug("清除用户权限缓存: userId={}", userId);
    }
}