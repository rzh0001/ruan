package com.ruanzh.sys.service.impl;

import com.ruanzh.context.SystemContext;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysAccountDeptMapper;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysAccountDept;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.SysDataPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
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
public class SysAccountServiceImpl extends BaseServiceImpl<SysAccountMapper, SysAccount>
        implements SysAccountService, ApplicationEventPublisherAware {

    private final PasswordPolicyService passwordPolicyService;
    private final SysRoleMapper sysRoleMapper;
    private final SysAccountRoleMapper sysAccountRoleMapper;
    private final SysAccountDeptMapper sysAccountDeptMapper;
    private final SysDataPermissionMapper sysDataPermissionMapper;
    private final com.ruanzh.util.RedisUtil redisUtil;

    /** 事件发布器（通知 PM 项目域权限缓存按 accountId 失效；单测直接 new 时为 null，跳过发布）。 */
    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * 账号更新成功后清 API Key 认证的账号快照缓存（重要-2 闭环）：账号被禁用/状态变更后，
     * 该账号的 {@code LoginAccount} 快照立即失配（递增账号级代际版本号，旧代际缓存不再命中），
     * 不把旧快照继续下发。失效在事务提交后执行（消除「清缓存后、提交前」并发回填旧快照的竞态）；
     * 失败只告警（TTL 60s 兜底）。
     */
    @Override
    public void updateSuccess(SysAccount entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        if (eventPublisher != null) {
            // 账号更新（含停用/状态变更）→ 通知 PM 项目域权限缓存按 accountId 失效（提交后执行）
            eventPublisher.publishEvent(PermissionCacheEvictEvent.forAccount(this, entity.getId()));
        }
        if (redisUtil == null) {
            return;
        }
        Runnable invalidate = () -> {
            try {
                com.ruanzh.auth.apikey.ApiKeyAccountCache.evictAccountCache(entity.getId(), redisUtil);
            } catch (RuntimeException e) {
                log.warn("[API Key] 账号更新后失效账号快照缓存失败（忽略，TTL 兜底）: accountId={}", entity.getId(), e);
            }
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            invalidate.run();
                        }
                    });
        } else {
            invalidate.run();
        }
    }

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

    /**
     * 删除账户成功后软删其关联行（逻辑删除是 UPDATE，外键 ON DELETE CASCADE 不触发，必须显式清理）。
     *
     * <p>清理 sys_account_role / sys_account_dept / sys_data_permission 中该账户的行：
     * 通过 MyBatis-Flex 的 {@code deleteByQuery} 生成
     * {@code UPDATE ... SET deleted=1, delete_time=<毫秒> WHERE account_id=? AND deleted=0}，
     * 同一事务内与主表删除一并提交/回滚（事务边界在 {@code BaseServiceImpl.deleteEntity}）。</p>
     */
    @Override
    public void deleteSuccess(SysAccount entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeleteAccountRelations(List.of(entity.getId()));
    }

    /** 批量删除账户：按账户 id 列表一次性 IN 软删其关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysAccount> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> accountIds = entities.stream()
                .filter(java.util.Objects::nonNull)
                .map(SysAccount::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        softDeleteAccountRelations(accountIds);
    }

    /**
     * 软删指定账户的关联行（account_role / account_dept / data_permission）。
     */
    private void softDeleteAccountRelations(List<UUID> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return;
        }
        // sys_account_dept / sys_data_permission 注册了数据权限维度表：非超管执行 deleteByQuery 时
        // 方言会注入 dataScope/owner 条件，只能删掉「操作者权限范围内」的关联行 → 残留。
        // 关联清理是删除主表的内部副作用，必须绕过数据权限过滤（等价于系统内部查询）。
        SystemContext.runAsInternal(() -> {
            // 按 id 列表一次性 IN 清理（每个关联表 1 条 UPDATE），避免逐 id 循环的 N×3 条 SQL。
            sysAccountRoleMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysAccountRole::getAccountId).in(accountIds));
            sysAccountDeptMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysAccountDept::getAccountId).in(accountIds));
            sysDataPermissionMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysDataPermission::getAccountId).in(accountIds));
        });
    }

}
