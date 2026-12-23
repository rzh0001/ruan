package com.ruanzh.user.base;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.user.config.UserDataPermissionConfig;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 INSERT 监听器调度验证：通过 MyBatis-Flex 的 {@link TableInfo#invokeOnInsertListener(Object)}
 * （{@code EntitySqlProvider} 在 insert 前调用的真实入口，含 listener 选择/缓存）验证
 * {@link UserOwnedInsertListener} 被调度并强制覆盖客户端传入的 {@code accountId}。
 */
class UserOwnedInsertListenerDispatchTest {

    @BeforeEach
    void setUp() throws Exception {
        // 确保 UserOwnedInsertListener 已注册（通过真实 Config 构造器注册，与生产一致）
        new UserDataPermissionConfig();
        // 清 TableInfo 的静态 insertListenerCache：确保 listener 列表在当前注册状态下重新捕获
        Field cacheField = TableInfo.class.getDeclaredField("insertListenerCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<Class<?>, ?> cache = (Map<Class<?>, ?>) cacheField.get(null);
        cache.remove(UserApiKey.class);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private static void loginAs(UUID accountId) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void invokeOnInsertListener_registeredListenerForcedOverridesForgedAccountId() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);

        // 客户端伪造的 accountId（另一个账户）：会被强制覆盖为当前登录账户
        UserApiKey entity = new UserApiKey();
        entity.setAccountId(UUID.randomUUID());
        entity.setName("my-key");

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(UserApiKey.class);
        // 真实调度入口：EntitySqlProvider 在 insert 前调用（含 listener 选择/缓存）
        tableInfo.invokeOnInsertListener(entity);

        assertEquals(accountId, entity.getAccountId(), "INSERT 时强制覆盖客户端传入的 accountId 为当前登录账户");
    }

    @Test
    void invokeOnInsertListener_fillsNullAccountIdFromLogin() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);

        UserApiKey entity = new UserApiKey();
        entity.setName("my-key");
        TableInfoFactory.ofEntityClass(UserApiKey.class).invokeOnInsertListener(entity);

        assertEquals(accountId, entity.getAccountId(), "accountId 为 null 时自动回填当前登录账户");
    }

    @Test
    void invokeOnInsertListener_failsClosedWhenNoLoginContext() {
        LoginAccountContext.clear();
        UserApiKey entity = new UserApiKey();
        entity.setName("my-key");

        assertThrows(BusinessException.class,
                () -> TableInfoFactory.ofEntityClass(UserApiKey.class).invokeOnInsertListener(entity),
                "无登录上下文写入个人域必须失败关闭（不写 null account_id）");
        assertEquals(null, entity.getAccountId());
    }

    @Test
    void listener_isRegisteredForUserOwnedEntity_andInvokedThroughRealDispatch() {
        // 确认监听器在 FlexGlobalConfig 的 UserOwnedEntity 监听器列表中（真实注册，不是 mock）
        boolean registered = FlexGlobalConfig.getDefaultConfig()
                .getSupportedInsertListener(UserOwnedEntity.class).stream()
                .anyMatch(l -> l instanceof UserOwnedInsertListener);
        assertTrue(registered, "UserOwnedInsertListener 必须注册到 UserOwnedEntity");
    }
}
