package com.ruanzh.user.service;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.base.BaseService;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.user.entity.dto.UserApiKeyCreateDto;
import com.ruanzh.user.entity.dto.UserApiKeyQueryDto;
import com.ruanzh.user.entity.vo.UserApiKeyCreatedVO;
import com.ruanzh.user.entity.vo.UserApiKeyVO;

import java.util.List;
import java.util.UUID;

/**
 * API Key 生命周期服务（用户自管：任意登录用户只能管理自己的 Key）。
 *
 * <p><b>个人隐私域语义</b>：{@code sys_api_key} 由 {@code UserScopeProvider} 强制注入
 * {@code account_id = 当前登录账户}——superAdmin / dataScope=ALL 也不例外；所有读写都只能作用于
 * 当前账户的行，越权 id（他人 key）查不到 → 按「不存在」404 语义处理。</p>
 *
 * <p>不再需要 {@code sys:apikey:manage} 权限码（controller 使用 {@code @RequirePermission} 体系）；
 * 本接口不写 sys_login_log（agent 无登录会话语义）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public interface UserApiKeyService extends BaseService<UserApiKey> {

    /**
     * 创建 Key（归属当前登录账户，不接受 accountId 入参）：生成新 {@code pk_[0-9a-z]{8,28}} +
     * 新 {@code sk_<随机>}，库里只存 secret_hash；secret 仅本次响应返回一次（不落日志/审计）。
     */
    UserApiKeyCreatedVO create(UserApiKeyCreateDto dto);

    /**
     * 列表（仅当前登录账户的 key；只含公开元数据：key 公开标识 / allowedPermissionCodes / 时间等，不含 secret_hash 与 secret）。
     */
    Page<UserApiKeyVO> pageQuery(UserApiKeyQueryDto dto);

    /**
     * 删除/吊销（仅当前账户的 key；他人 key 视为不存在 404）：置 {@code revoked=1} 并写 Redis 黑名单
     * （{@code apikey:revoked:{sha256(key)}}），不物理删、不逻辑删行（历史审计按 key 归属）。
     */
    void revoke(UUID id);

    /**
     * 轮换（仅当前账户的 key；他人 key 视为不存在 404）：<b>新建一行</b>、生成新 {@code pk_} +
     * 新 {@code sk_}，旧行置 {@code revoked=1} 立即吊销（并写旧 key 黑名单）；新 secret 仅本次响应返回一次。
     */
    UserApiKeyCreatedVO rotate(UUID id);

    /**
     * 修改允许的接口权限码上限（仅当前账户的 key；他人 key 视为不存在 404；
     * 写入校验 ⊆ 账户实际可达码）。
     */
    UserApiKeyVO updateAllowedPermissionCodes(UUID id, List<String> allowedPermissionCodes);

    /**
     * 认证器节流更新用：系统内部读取 key 行（内部查询上下文，不走请求级快照）。
     */
    UserApiKey getByIdInInternalContext(UUID id);
}
