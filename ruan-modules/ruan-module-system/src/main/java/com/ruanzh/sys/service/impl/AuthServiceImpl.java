package com.ruanzh.sys.service.impl;
import java.util.List;
import java.util.UUID;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.AppProperties;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.context.SystemContext;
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
import com.ruanzh.sys.service.biz.LoginAttemptLimiter;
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
import org.springframework.transaction.annotation.Transactional;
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
    private final AppProperties appProperties;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean register(RegisterReq registerReq) {
        // 注册是匿名入口：查重与配置读取属于已授权的业务查询，显式声明内部身份
        return SystemContext.callAsInternal(() -> doRegister(registerReq));
    }

    private boolean doRegister(RegisterReq registerReq) {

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
        sysAccount.setAccountType(SysAccountConstant.ACCOUNT_TYPE_USER);

        // 注册激活策略：true 保持直接激活（本地测试）；false 走邮件激活流程（生产默认）
        if (appProperties.getRegister().isAutoActivate()) {
            sysAccount.setStatus(SysAccountConstant.STATUS_ACTIVATE)
                      .setActivationToken(null)
                      .setActivationExpired(null);
        } else {
            sysAccount.setStatus(SysAccountConstant.STATUS_INACTIVATE)
                      .setActivationToken(randomUtil.randomString(64))
                      .setActivationExpired(LocalDateTime.now().plusDays(SysAccountConstant.EXPIRED_DAYS));
        }
        accountMapper.insert(sysAccount);

        // 写入初始密码历史：与账户 INSERT 同属注册事务，历史写入失败则整个注册回滚
        recordPasswordHistory(sysAccount.getId(), encryptedPassword);

        // 事件放到事务提交后发布，避免异步监听器在回滚的注册上发出激活邮件
        RegisterEvent event = new RegisterEvent(this, sysAccount);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventPublisher.publishEvent(event);
                }
            });
        } else {
            // 无事务上下文（如单元测试）直接发布
            eventPublisher.publishEvent(event);
        }
        return true;
    }

    @Override
    public LoginRes login(LoginByPasswordReq loginReq) {
        // 限流前置在账号查询之前：账号/IP 锁定对「存在/不存在」的账号返回同样文案，避免被用作账号枚举 oracle
        loginAttemptLimiter.checkLocked(loginReq.getLoginName(), ipUtil.getIp());
        // 登录前尚未建立会话：账号查询显式声明为内部业务查询，避免匿名 1=0 误伤
        SysAccount byLoginName = SystemContext.callAsInternal(() ->
                sysAccountBizService.findByLoginName(loginReq.getLoginName())
                        .orElseThrow(() -> new BusinessException("账户名或密码错误")));
        return doLogin(byLoginName, loginReq.getPassword());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean activate(String token) {
        // 激活链接是匿名入口：查账号 + 按 id 更新账户状态都必须以内部查询身份执行。
        // 只包查询不够——UpdateChain 的 UPDATE 若不在内部身份下，数据权限方言会对匿名请求注入 1=0，
        // 导致有效 token 也「更新 0 行」并恒抛「激活链接已失效」。
        return SystemContext.callAsInternal(() -> doActivate(token));
    }

    private boolean doActivate(String token) {
        SysAccount sysAccount = sysAccountBizService.findByActivationToken(token)
                .orElseThrow(() -> new BusinessException("激活链接错误"));
        if (sysAccount.getActivationExpired().isBefore(LocalDateTime.now())) {
            throw new BusinessException("激活链接失效");
        }

        if (!UpdateChain.of(SysAccount.class)
                // .from(ACCOUNT)
                .set(SysAccount::getStatus, 1)
                .set(SysAccount::getActivationToken, null)
                .set(SysAccount::getActivationExpired, null)
                .set(SysAccount::getActivationDate, LocalDateTime.now())
                .where(SysAccount::getId).eq(sysAccount.getId())
                .update()) {
            // 并发激活/令牌已失效时无行可改，不能当成功发布事件
            throw new BusinessException("激活链接已失效");
        }

        // 事件放到事务提交后发布：监听器会发欢迎邮件，回滚的激活绝不能发
        ActivateEvent event = new ActivateEvent(this, sysAccount);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventPublisher.publishEvent(event);
                }
            });
        } else {
            // 无事务上下文直接发布
            eventPublisher.publishEvent(event);
        }
        return true;
    }

    @Override
    public LoginRes loginByEmail(LoginByEmailReq loginReq) {
        // 先校验 Redis 中的邮箱验证码（一次性、常量时间比较），绝不回退为密码校验。
        // 验证码校验通过后再查账户；账户不存在也返回统一的「邮箱或验证码错误」，避免用户枚举。
        emailVerificationCodeService.verifyCode(loginReq.getEmail(), loginReq.getCode());
        // 验证码校验通过后才按邮箱查账号，显式声明内部业务查询身份
        SysAccount byEmail = SystemContext.callAsInternal(() ->
                sysAccountBizService.findByEmail(loginReq.getEmail())
                        .orElseThrow(() -> new BusinessException("邮箱或验证码错误")));
        return finishLogin(byEmail);
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String rawPassword) {
        String ip = ipUtil.getIp();
        if (!PasswordUtil.verifyPassword(rawPassword, sysAccount.getPassword())) {
            // 密码错误：Redis INCR 原子计数（账号 + IP 两维度），达阈值当次即同步锁定生效，
            // 不再依赖异步监听器事后 disable（原实现本次请求不受限、并发窗口内可继续爆破）
            LoginAttemptLimiter.FailureResult failure =
                    loginAttemptLimiter.recordFailure(sysAccount.getLoginName(), ip);
            if (failure.accountLocked()) {
                // 与原有账号锁定语义一致：踢下线 + Sa-Token 封禁（同 TTL），后续请求由 checkDisable 拒绝
                StpUtil.kickout(sysAccount.getId());
                StpUtil.disable(sysAccount.getId(), failure.lockSeconds());
            }
            // 事件仅做异步审计日志与（账号锁定时）封禁通知邮件，不再参与计数/锁定
            LoginFailedEvent event = new LoginFailedEvent(this, sysAccount, ip,
                    failure.accountLocked(), failure.lockSeconds());
            eventPublisher.publishEvent(event);
            throw new PasswordErrorEx();
        }
        // 登录成功：清除该账号的失败计数，避免历史失败累计误锁
        loginAttemptLimiter.clearAccountFailures(sysAccount.getLoginName());
        return finishLogin(sysAccount);
    }

    /**
     * 凭据校验通过后的统一登录流程：封禁/状态检查 → 构建登录账户 → 建立 Sa-Token 会话。
     *
     * <p>会话尚未建立时读取角色/权限/部门（buildLoginAccount）与回填 sys_account.pwd_update_time
     * 属于认证期身份查询，用 <b>认证上下文</b>（{@code callAsAuthentication}）而非内部查询标记：
     * 只放行 {@code AUTH_METADATA_TABLES} 白名单（sys_account/sys_account_dept/sys_role/
     * sys_role_permission/sys_permission/sys_dept/sys_position），更收窄。上下文只包住 DB 段，
     * 会话建立（StpUtil.login）与事件发布放到上下文外，缩小特权窗口。</p>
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

        // 密码过期（pwdUpdateTime + security.password.expire.days <= now）与首登/重置场景共用
        // 同一套「强制改密」机制：不拒绝登录，而是签发受限会话（MustChangePasswordInterceptor 只放行
        // 改密/账户信息/密码状态/登出），响应 mustChangePassword=true 供前端引导。
        // 新建/刚改密/刚重置账户 pwdUpdateTime=now → 不会误伤；expire.days<=0 或 pwdUpdateTime=null → 不过期。
        boolean passwordExpired = passwordPolicyService.isPasswordExpired(sysAccount);

        // 先构建完整的登录账户信息，全部成功后再建立 Sa-Token 会话。
        // 避免 StpUtil.login 已建会话但 buildLoginAccount 抛异常时，
        // 留下「已登录却无 LoginAccount」的会话，导致数据权限无上下文可依。
        // 认证上下文只包住 DB 段（buildLoginAccount：角色/权限/部门/职位加载）；会话建立与事件发布在上下文外。
        LoginAccount loginAccount;
        try {
            loginAccount = SystemContext.callAsAuthentication(() -> permissionLoadService.buildLoginAccount(sysAccount));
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

        // 出厂超管/重置密码后强制首登改密、或密码已过期：会话打标记供接口层拦截，响应带标记供前端引导
        LoginRes loginRes = new LoginRes(tokenInfo.getTokenValue(), loginAccount);
        if (Boolean.TRUE.equals(sysAccount.getMustChangePassword()) || passwordExpired) {
            StpUtil.getSession().set(Constants.MUST_CHANGE_PASSWORD_KEY, Boolean.TRUE);
            loginRes.setMustChangePassword(true);
        }
        return loginRes;
    }


    /**
     * 修改当前账户密码：校验旧密码 → 强度+历史校验 → 更新并记录历史。
     *
     * @param accountId 账户ID
     * @param req       改密参数（旧密码、新密码）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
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
                .set(SysAccount::getMustChangePassword, false)
                .where(SysAccount::getId).eq(accountId)
                .update();

        // 写入历史并清理超出保留数量的旧记录：与密码更新同事务，历史失败则改密回滚
        recordPasswordHistory(accountId, encrypted);

        // 改密成功后清除会话级强制标记，恢复全部接口访问；放事务提交后，避免回滚后误清会话
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    clearMustChangePasswordSessionFlag();
                }
            });
        } else {
            // 无事务上下文直接清理
            clearMustChangePasswordSessionFlag();
        }

        log.info("账户改密成功: accountId={}", accountId);
    }

    /** 清除当前会话的强制改密标记（仅当登录态存在时）。 */
    private void clearMustChangePasswordSessionFlag() {
        if (StpUtil.isLogin()) {
            StpUtil.getSession().delete(Constants.MUST_CHANGE_PASSWORD_KEY);
        }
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
    @Transactional(rollbackFor = Exception.class)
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
                .set(SysAccount::getMustChangePassword, true)
                .where(SysAccount::getId).eq(accountId)
                .update();

        // 写入历史：与密码更新同事务，历史失败则重置回滚
        recordPasswordHistory(accountId, encrypted);
        // 重置密码后强制该账户重新登录：放事务提交后，避免回滚后把用户踢下线
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    StpUtil.kickout(accountId);
                }
            });
        } else {
            // 无事务上下文直接踢出
            StpUtil.kickout(accountId);
        }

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
     * <p>密码历史是「最近 N 次不可复用」策略的唯一依据：写入失败若被吞掉，
     * 策略会静默失效。因此不再捕获异常，而是让异常向上抛出，由调用方事务整体回滚——
     * 改密/重置/注册时，账户密码更新与历史写入要么都成功，要么都不生效。</p>
     */
    private void recordPasswordHistory(UUID accountId, String encryptedPassword) {
        SysPasswordHistory history = SysPasswordHistory.builder()
                .accountId(accountId)
                .password(encryptedPassword)
                .build();
        sysPasswordHistoryService.save(history);
        sysPasswordHistoryService.pruneHistory(accountId, passwordPolicyService.getPasswordHistoryCount());
    }


}
