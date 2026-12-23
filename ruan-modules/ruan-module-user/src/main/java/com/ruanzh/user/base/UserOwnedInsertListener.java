package com.ruanzh.user.base;

import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.ErrorCode;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

/**
 * 个人域 INSERT 自动回填监听器：{@link UserOwnedEntity} 插入时自动设置
 * {@code accountId = 当前登录账户}，并拒绝无登录上下文的写入（失败关闭）。
 *
 * <p>为什么必须失败关闭：个人域行按 {@code account_id} 隔离，若 insert 时 {@code account_id} 为
 * null，该行不属于任何账户——所有用户都查不到（等同行丢失），且违反「个人域表的 DB 操作自动装配
 * account_id = 当前登录账户」的 owner 决策。因此无登录上下文（定时任务/@Async/匿名）直接抛
 * {@link BusinessException}，绝不写 null。</p>
 *
 * <p><b>强制覆盖</b>：客户端传入的 {@code accountId} 一律被覆盖为当前登录账户（不信任入参）；
 * <b>按精确实体注册</b>（{@code UserOwnedEntity}，不走 {@code user_*} 通配自动回填），且个人域表的
 * {@code account_id} 归属禁止 UPDATE/DELETE 修改。</p>
 *
 * <p><b>注册方式</b>：{@code UserDataPermissionConfig} 用
 * {@code FlexGlobalConfig.getDefaultConfig().registerInsertListener(listener, UserOwnedEntity.class)}
 * 注册；MyBatis-Flex 的监听器匹配用 {@code isAssignableFrom}（见
 * {@code FlexGlobalConfig.findSupportedListeners}），所以注册在 {@link UserOwnedEntity} 上对
 * 其所有子类实体（如 {@code UserApiKey}）都生效；与只注册在 {@code BaseEntity} 上的全局
 * {@code MybatisInsertListener} 互不冲突（两者都会被调用）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class UserOwnedInsertListener implements InsertListener {

    /**
     * 解析当前登录账户 ID（优先请求级快照 {@code LoginAccountContext}，无快照时回退 Sa-Token 会话）。
     *
     * @return 当前登录账户 ID；未登录/无上下文返回 null
     */
    public static UUID currentAccountId() {
        return SaTokenUtils.getLoginIdAsUuid();
    }

    @Override
    public void onInsert(Object entity) {
        if (!(entity instanceof UserOwnedEntity owned)) {
            return;
        }
        UUID accountId = currentAccountId();
        if (accountId == null) {
            // 失败关闭：个人域行绝不能写入 null account_id（沦为无主行/隐私泄漏风险）
            log.warn("[个人域] INSERT 无登录上下文，拒绝写入个人域表: entity={}", entity.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.DATA_INVALID, "无登录上下文，不能写入个人域数据");
        }
        // 强制覆盖客户端传入的 account_id：个人域行的归属只认当前登录账户，绝不信任调用方入参
        if (owned.getAccountId() != null && !accountId.equals(owned.getAccountId())) {
            log.warn("[个人域] INSERT accountId 与当前登录账户不一致，已强制覆盖为当前账户: entity={}, expected={}, actual={}",
                    entity.getClass().getSimpleName(), accountId, owned.getAccountId());
        }
        owned.setAccountId(accountId);
    }
}
