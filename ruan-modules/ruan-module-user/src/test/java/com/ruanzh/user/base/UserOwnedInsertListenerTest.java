package com.ruanzh.user.base;

import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link UserOwnedInsertListener}：个人域 INSERT 自动回填 accountId = 当前登录账户；
 * 无登录上下文失败关闭（绝不写 null）；不误伤非个人域实体。
 */
class UserOwnedInsertListenerTest {

    private final UserOwnedInsertListener listener = new UserOwnedInsertListener();

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    /** 测试用个人域实体。 */
    static class ProbeOwned extends UserOwnedEntity {
    }

    private static void loginAs(UUID accountId) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void insert_setsAccountIdFromCurrentLogin() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        ProbeOwned entity = new ProbeOwned();
        listener.onInsert(entity);
        assertEquals(accountId, entity.getAccountId(), "insert 自动回填当前登录账户");
    }

    @Test
    void insert_noLoginContext_failsClosed() {
        ProbeOwned entity = new ProbeOwned();
        BusinessException ex = assertThrows(BusinessException.class, () -> listener.onInsert(entity));
        assertEquals(ErrorCode.DATA_INVALID.getCode(), ex.getCode());
        assertNull(entity.getAccountId(), "失败时不写 accountId（绝不落 null 行）");
    }

    @Test
    void insert_existingDifferentAccountId_isForceOverwrittenToCurrentLogin() {
        UUID login = UUID.randomUUID();
        loginAs(login);
        ProbeOwned entity = new ProbeOwned();
        entity.setAccountId(UUID.randomUUID());
        listener.onInsert(entity);
        assertEquals(login, entity.getAccountId(),
                "强制覆盖客户端传入的 account_id：归属只认当前登录账户（不信任入参）");
    }

    @Test
    void insert_existingSameAccountId_kept() {
        UUID login = UUID.randomUUID();
        loginAs(login);
        ProbeOwned entity = new ProbeOwned();
        entity.setAccountId(login);
        listener.onInsert(entity);
        assertEquals(login, entity.getAccountId());
    }

    /** 非个人域普通 BaseEntity 子类（测试：不应被 UserOwnedInsertListener 误伤）。 */
    static class PlainBase extends com.ruanzh.base.BaseEntity {
    }

    @Test
    void insert_nonOwnedEntity_ignored() {
        // 非 UserOwnedEntity 不受影响（不抛异常、不修改）
        Object other = new Object();
        listener.onInsert(other);
        // 普通 BaseEntity 子类也不会被误伤（无登录上下文也不抛）
        PlainBase plain = new PlainBase();
        listener.onInsert(plain);
    }
}
