package com.ruanzh.sys.service.impl;
import java.util.List;
import java.util.UUID;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysPasswordHistory;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.UpdateProfileReq;

import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.sys.event.LoginEvent;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.biz.DataScopeMergeService;
import com.ruanzh.sys.service.biz.EmailVerificationCodeService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 * AuthServiceImpl 授权服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final AccountMapper accountMapper;
    private final RandomUtils randomUtil;
    private final ApplicationEventPublisher eventPublisher;
    private final IpUtil ipUtil;
    private final PermissionLoadService permissionLoadService;
    private final PasswordPolicyService passwordPolicyService;
    private final SysPasswordHistoryService sysPasswordHistoryService;
    private final DataScopeMergeService dataScopeMergeService;
    private final EmailVerificationCodeService emailVerificationCodeService;

    @Override
    public boolean register(RegisterReq registerReq) {

        // 注册开关：security.register.enabled=false 时关闭自助注册
        if (!passwordPolicyService.isRegisterEnabled()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "注册通道已关闭，请联系管理员创建账户");
        }

        // 密码强度校验（注册无历史，仅强度规则）
        passwordPolicyService.validatePassword(registerReq.getPassword());

        sysAccountBizService.findByLoginName(registerReq.getLoginName()).ifPresent(account -> {
            throw new BusinessException("账户名已被使用: {}", registerReq.getLoginName());
        });
        sysAccountBizService.findByEmail(registerReq.getEmail()).ifPresent(account -> {
            throw new BusinessException("邮箱已被使用: {}", registerReq.getEmail());
        });

        // 将DTO转换为Entity
        SysAccount sysAccount = registerReq.toEntity();
        
        // 加密密码
        String encryptedPassword = PasswordUtil.encryptPassword(registerReq.getPassword());
        sysAccount.setPassword(encryptedPassword);
        sysAccount.setPwdUpdateTime(LocalDateTime.now());
        
        // 直接设置为激活状态，用于测试
        sysAccount.setStatus(SysAccountConstant.STATUS_ACTIVATE)
                  .setAccountType(SysAccountConstant.ACCOUNT_TYPE_USER)
                  .setActivationToken(null)
                  .setActivationExpired(null);
        accountMapper.insert(sysAccount);

        // 写入初始密码历史
        recordPasswordHistory(sysAccount.getId(), encryptedPassword);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(LoginByPasswordReq loginReq) {
        SysAccount byLoginName = sysAccountBizService.findByLoginName(loginReq.getLoginName())
                                                  .orElseThrow(() -> new BusinessException("账户名或密码错误"));
        return doLogin(byLoginName, loginReq.getPassword());
    }

    @Override
    public boolean activate(String token) {
        SysAccount sysAccount = sysAccountBizService.findByActivationToken(token)
                                                 .orElseThrow(() -> new BusinessException("激活链接错误"));
        if (sysAccount.getActivationExpired().isBefore(LocalDateTime.now())) {
            throw new BusinessException("激活链接失效");
        }

        UpdateChain.of(SysAccount.class)
                   // .from(ACCOUNT)
                   .set(SysAccount::getStatus, 1)
                   .set(SysAccount::getActivationToken, null)
                   .set(SysAccount::getActivationExpired, null)
                   .set(SysAccount::getActivationDate, LocalDateTime.now())
                   .where(SysAccount::getId).eq(sysAccount.getId())
                   .update();

        ActivateEvent event = new ActivateEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes loginByEmail(LoginByEmailReq loginReq) {
        // 先校验 Redis 中的邮箱验证码（一次性、常量时间比较），绝不回退为密码校验。
        // 验证码校验通过后再查账户；账户不存在也返回统一的「邮箱或验证码错误」，避免用户枚举。
        emailVerificationCodeService.verifyCode(loginReq.getEmail(), loginReq.getCode());
        SysAccount byEmail = sysAccountBizService.findByEmail(loginReq.getEmail())
                                              .orElseThrow(() -> new BusinessException("邮箱或验证码错误"));
        return finishLogin(byEmail);
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String rawPassword) {
        if (!PasswordUtil.verifyPassword(rawPassword, sysAccount.getPassword())) {
            LoginFailedEvent event = new LoginFailedEvent(this, sysAccount, ipUtil.getIp());
            eventPublisher.publishEvent(event);
            throw new PasswordErrorEx();
        }
        return finishLogin(sysAccount);
    }

    /**
     * 凭据校验通过后的统一登录流程：封禁/状态检查 → 构建登录账户 → 建立 Sa-Token 会话。
     *
     * @param sysAccount 已通过凭据校验的账户
     * @return 登录响应
     */
    private LoginRes finishLogin(SysAccount sysAccount) {
        StpUtil.checkDisable(sysAccount.getId()); // 检查封禁

        String ip = ipUtil.getIp();

        if (sysAccount.getStatus() == SysAccountConstant.STATUS_BLOCKED) {
            throw new BusinessException(ErrorCode.USER_BLOCKED);
        }

        if (sysAccount.getStatus() == SysAccountConstant.STATUS_INACTIVATE) {
            throw new BusinessException("账户未激活，请先激活账户");
        }

        // 登录成功：补录密码最后修改时间（存量账户回填）。
        // 注意：不能在每次登录时写入密码历史——那会让历史表被当前口令的副本占满，
        // 使"最近 N 次不可重用"策略失效，并给每次登录增加一次 INSERT+SELECT+DELETE。
        // 历史只在改密/重置密码时记录（见 changePassword / resetPassword）。
        if (sysAccount.getPwdUpdateTime() == null) {
            sysAccount.setPwdUpdateTime(LocalDateTime.now());
        }

        // 先构建完整的登录账户信息，全部成功后再建立 Sa-Token 会话。
        // 避免 StpUtil.login 已建会话但 buildLoginAccount 抛异常时，
        // 留下「已登录却无 LoginAccount」的会话，导致数据权限无上下文可依。
        LoginAccount loginAccount;
        try {
            loginAccount = permissionLoadService.buildLoginAccount(sysAccount);
        } catch (RuntimeException e) {
            // 权限加载失败：登录整体失败，绝不留下半成品会话
            log.error("构建登录账户失败，终止登录: userId={}", sysAccount.getId(), e);
            throw new BusinessException("权限信息加载失败，请稍后重试");
        }

        StpUtil.login(sysAccount.getId());

        // 设置登录时间和IP
        loginAccount.setLastLoginTime(LocalDateTime.now());
        loginAccount.setLastLoginIp(ip);

        // 登录会话一建立就写入 LoginAccount，消除无权限上下文的窗口期
        StpUtil.getSession().set(Constants.LOGIN_USER_KEY, loginAccount);
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();

        // 发送登录成功通知
        LoginEvent event = new LoginEvent(this, sysAccount, ip);
        eventPublisher.publishEvent(event);

        // 返回包含token和用户信息的登录响应
        return new LoginRes(tokenInfo.getTokenValue(), loginAccount);
    }


    /**
     * 修改当前账户密码：校验旧密码 → 强度+历史校验 → 更新并记录历史。
     *
     * @param accountId 账户ID
     * @param req       改密参数（旧密码、新密码）
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public void changePassword(UUID accountId, ChangePasswordReq req) {
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在");
        }

        // 校验旧密码
        if (!PasswordUtil.verifyPassword(req.getOldPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "原密码不正确");
        }

        // 新密码强度 + 历史校验
        passwordPolicyService.validateNewPassword(accountId, req.getNewPassword());

        // 加密并更新
        String encrypted = PasswordUtil.encryptPassword(req.getNewPassword());
        SysAccount update = new SysAccount();
        update.setId(accountId);
        update.setPassword(encrypted);
        update.setPwdUpdateTime(LocalDateTime.now());
        UpdateChain.of(SysAccount.class)
                // .from(ACCOUNT)
                .set(SysAccount::getPassword, encrypted)
                .set(SysAccount::getPwdUpdateTime, LocalDateTime.now())
                .where(SysAccount::getId).eq(accountId)
                .update();

        // 写入历史并清理超出保留数量的旧记录
        recordPasswordHistory(accountId, encrypted);

        log.info("账户改密成功: accountId={}", accountId);
    }

    /**
     * 当前登录用户自助更新个人资料：仅更新请求中非 null 的字段，并同步会话中的登录账户。
     *
     * @param accountId 当前账户ID
     * @param req       个人资料更新参数
     * @return 更新后的登录账户（与 account-info 同结构）
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public LoginAccount updateProfile(UUID accountId, UpdateProfileReq req) {
        if (req == null) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "请求参数不能为空");
        }
        if (accountId == null) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "账户ID不能为空");
        }
        // 防御纵深：service 层同样校验 accountId 与当前登录人一致，避免其他调用方传入他人 ID 越权修改
        UUID loginId = SaTokenUtils.getLoginIdAsUuid();
        if (!accountId.equals(loginId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能修改当前登录账户的资料");
        }

        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在");
        }

        // 统一 trim 归一化：校验、写库、会话同步三处都使用归一化后的值，避免空白绕过查重或写入脏数据
        String nickname = normalize(req.getNickname());
        String mobile = normalize(req.getMobile());
        String email = normalize(req.getEmail());
        String avatar = normalize(req.getAvatar());
        String realName = normalize(req.getRealName());

        // 邮箱唯一性校验（排除自身）
        if (email != null && !email.isEmpty()) {
            sysAccountBizService.findByEmail(email).ifPresent(existing -> {
                if (!accountId.equals(existing.getId())) {
                    throw new BusinessException(ErrorCode.DATA_INVALID, "邮箱已被使用");
                }
            });
        }

        // 手机号唯一性校验（排除自身）
        if (mobile != null && !mobile.isEmpty()) {
            sysAccountBizService.findByMobile(mobile).ifPresent(existing -> {
                if (!accountId.equals(existing.getId())) {
                    throw new BusinessException(ErrorCode.DATA_INVALID, "手机号已被使用");
                }
            });
        }

        // 仅更新非 null 字段，避免空 SET 子句
        UpdateChain<SysAccount> chain = UpdateChain.of(SysAccount.class);
        boolean changed = false;
        if (nickname != null) {
            chain.set(SysAccount::getNickname, nickname);
            changed = true;
        }
        if (mobile != null) {
            chain.set(SysAccount::getMobile, mobile);
            changed = true;
        }
        if (email != null) {
            chain.set(SysAccount::getEmail, email);
            changed = true;
        }
        if (avatar != null) {
            chain.set(SysAccount::getAvatar, avatar);
            changed = true;
        }
        if (realName != null) {
            chain.set(SysAccount::getRealName, realName);
            changed = true;
        }
        if (changed) {
            chain.where(SysAccount::getId).eq(accountId).update();
        }

        // 取当前会话登录账户；会话缺失时按最新 DB 记录重建，保留当前部门等会话上下文。
        LoginAccount sessionAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
        LoginAccount base = sessionAccount;
        if (base == null) {
            SysAccount fresh = sysAccountService.getById(accountId);
            if (fresh == null) {
                throw new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在，无法同步登录会话");
            }
            base = permissionLoadService.buildLoginAccount(fresh);
        }
        if (!changed) {
            // 没有字段实际变更，直接返回现有会话账户，不做无用会话写回
            return base;
        }

        // 在现有会话对象的副本上应用变更，保证顶栏/侧边栏用户信息即时生效
        LoginAccount updated = new LoginAccount();
        BeanUtils.copyProperties(base, updated);
        if (nickname != null) {
            updated.setNickname(nickname);
        }
        if (mobile != null) {
            updated.setMobile(mobile);
        }
        if (email != null) {
            updated.setEmail(email);
        }
        if (avatar != null) {
            updated.setAvatar(avatar);
        }
        if (realName != null) {
            updated.setRealName(realName);
        }

        // 会话写回放到事务提交后，避免提交失败时会话与 DB 不一致
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    SaTokenUtils.updateLoginAccount(updated);
                }
            });
        } else {
            // 无事务上下文（如单元测试）直接写回
            SaTokenUtils.updateLoginAccount(updated);
        }

        log.info("账户资料更新成功: accountId={}", accountId);
        return updated;
    }

    /** 去除前后空白；null 保持不变。 */
    private static String normalize(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 重置密码（管理员/找回密码场景）：仅强度校验，不校验旧密码。
     *
     * @param accountId 账户ID
     * @param newPassword 新密码
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public void resetPassword(UUID accountId, String newPassword) {
        if (accountId == null) {
            throw new BusinessException("账户ID不能为空");
        }
        // 强度 + 历史校验
        passwordPolicyService.validateNewPassword(accountId, newPassword);

        String encrypted = PasswordUtil.encryptPassword(newPassword);
        UpdateChain.of(SysAccount.class)
                .set(SysAccount::getPassword, encrypted)
                .set(SysAccount::getPwdUpdateTime, LocalDateTime.now())
                .where(SysAccount::getId).eq(accountId)
                .update();

        recordPasswordHistory(accountId, encrypted);
        // 重置密码后强制该账户重新登录
        StpUtil.kickout(accountId);

        log.info("账户密码已重置: accountId={}", accountId);
    }

    /**
     * 当前登录用户的密码是否已过期（需强制改密）。
     */
    @Override
    public boolean isPasswordExpired(UUID accountId) {
        SysAccount account = accountId == null ? null
                : sysAccountService.getById(accountId);
        return passwordPolicyService.isPasswordExpired(account);
    }

    /**
     * 会话级切换当前部门（方案B）：
     * 校验目标部门属于当前账户可切换部门 → 以目标部门为锚点重算数据权限 → 回写会话。
     * 超管不受可切换列表限制（其数据权限本就为 ALL）。
     *
     * @param accountId 当前账户ID
     * @param deptId    目标部门ID
     * @return 切换后重算数据权限的登录账户
     */
    @Override
    public LoginAccount switchDept(UUID accountId, UUID deptId) {
        if (accountId == null || deptId == null) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "账户ID与目标部门ID不能为空");
        }
        // 会话身份校验：只能切换自己的部门上下文，禁止传他人 accountId 越权重算会话
        UUID loginId = SaTokenUtils.getLoginIdAsUuid();
        if (loginId == null || !accountId.equals(loginId)) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "账户ID与当前登录用户不一致");
        }

        // 从会话取当前登录账户，缺失时按账户ID重新构建
        LoginAccount loginAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
        if (loginAccount == null) {
            SysAccount account = sysAccountService.getById(accountId);
            if (account == null) {
                throw new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在");
            }
            loginAccount = permissionLoadService.buildLoginAccount(account);
        }

        // 校验目标部门必须在可切换列表内（超管不受限）
        if (!Boolean.TRUE.equals(loginAccount.getSuperAdmin())) {
            List<com.ruanzh.common.DeptScopeOption> available =
                    dataScopeMergeService.buildAvailableDepts(sysAccountService.getById(accountId), deptId);
            boolean allowed = available != null && available.stream()
                    .anyMatch(opt -> deptId.equals(opt.getDeptId()));
            if (!allowed) {
                throw new BusinessException(ErrorCode.DATA_INVALID, "无权切换到该部门");
            }
        }

        // 原子切换：在副本上重算，全部成功后才写回会话，避免中途异常污染原会话对象
        LoginAccount updated = new LoginAccount();
        BeanUtils.copyProperties(loginAccount, updated);
        dataScopeMergeService.applyDeptScope(updated, deptId);
        updated.setAvailableDepts(
                dataScopeMergeService.buildAvailableDepts(sysAccountService.getById(accountId), deptId));

        // 写回会话，后续所有查询方言立即按新部门上下文过滤
        SaTokenUtils.updateLoginAccount(updated);

        log.info("会话部门切换成功: accountId={}, deptId={}, effectiveScope={}",
                accountId, deptId, updated.getEffectiveDataScope());
        return updated;
    }

    /**
     * 写入一条密码历史，并清理该账户超出保留数量的最旧记录。
     */
    private void recordPasswordHistory(UUID accountId, String encryptedPassword) {
        try {
            SysPasswordHistory history = SysPasswordHistory.builder()
                    .accountId(accountId)
                    .password(encryptedPassword)
                    .build();
            sysPasswordHistoryService.save(history);
            sysPasswordHistoryService.pruneHistory(accountId, passwordPolicyService.getPasswordHistoryCount());
        } catch (Exception e) {
            // 历史记录失败不阻断登录/改密主流程，仅记日志
            log.warn("记录密码历史失败: accountId={}", accountId, e);
        }
    }


}
