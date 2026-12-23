package com.ruanzh.apikey;

import com.ruanzh.common.LoginAccount;

import java.util.Set;
import java.util.UUID;

/**
 * API Key 认证通过后写入请求属性的身份对象。
 *
 * <p>包含公开标识（审计/日志可落）、绑定的账号与加载好的 {@link LoginAccount} 快照
 * （供 {@code LoginAccountContextInterceptor} 直接 {@code bind}，不建 Sa-Token 会话）、
 * 以及该 key 的 scope 白名单。</p>
 *
 * @param apiKeyId     sys_api_key.id
 * @param apiKeyPublic 公开标识 pk_...
 * @param accountId    绑定的 sys_account.id
 * @param loginAccount 已构建的登录账户快照（权限/角色/部门）
 * @param scopes       key 的 scope 白名单
 * @author ruanzh
 * @since 1.0
 */
public record ApiKeyIdentity(UUID apiKeyId,
                             String apiKeyPublic,
                             UUID accountId,
                             LoginAccount loginAccount,
                             Set<String> scopes) {

    public ApiKeyIdentity {
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
    }
}
