package com.ruanzh.sys.service;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysApiKey;
import com.ruanzh.sys.entity.dto.SysApiKeyCreateDto;
import com.ruanzh.sys.entity.dto.SysApiKeyQueryDto;
import com.ruanzh.sys.entity.vo.SysApiKeyCreatedVO;
import com.ruanzh.sys.entity.vo.SysApiKeyVO;

import java.util.List;
import java.util.UUID;

/**
 * API Key 生命周期服务（全局认证基建：创建 / 列表 / 吊销 / 轮换 / 改 scope）。
 *
 * <p>权限码 {@code sys:apikey:manage}（系统管理员）由 controller 校验；本接口不写 sys_login_log
 * （agent 无登录会话语义）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysApiKeyService extends BaseService<SysApiKey> {

    /**
     * 创建 Key：生成新 {@code pk_[0-9a-z]{8,28}} + 新 {@code sk_<随机>}，库里只存 secret_hash；
     * secret 仅本次响应返回一次（不落日志/审计）。
     */
    SysApiKeyCreatedVO create(SysApiKeyCreateDto dto);

    /**
     * 列表（仅公开元数据：key 公开标识 / scopes / 时间等，不含 secret_hash 与 secret）。
     */
    Page<SysApiKeyVO> pageQuery(SysApiKeyQueryDto dto);

    /**
     * 删除/吊销：置 {@code revoked=1} 并写 Redis 黑名单（{@code apikey:revoked:{sha256(key)}}），
     * 不物理删、不逻辑删行（历史审计按 key 归属）。
     */
    void revoke(UUID id);

    /**
     * 轮换：<b>新建一行</b>、生成新 {@code pk_} + 新 {@code sk_}，旧行置 {@code revoked=1} 立即吊销
     * （并写旧 key 黑名单）；新 secret 仅本次响应返回一次。
     */
    SysApiKeyCreatedVO rotate(UUID id);

    /**
     * 修改 scope 白名单（技术上限，不授予业务权限）。
     */
    SysApiKeyVO updateScopes(UUID id, List<String> scopes);

    /**
     * 认证器节流更新用：系统内部读取 key 行（内部查询上下文，不走请求级快照）。
     */
    SysApiKey getByIdInInternalContext(UUID id);
}
