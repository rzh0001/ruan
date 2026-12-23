package com.ruanzh.user.base;

import com.mybatisflex.annotation.Column;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

/**
 * 用户个人域实体基类：所有「属于某个账户」的隐私数据表继承本类。
 *
 * <p>个人域语义（owner 决策，不可偏离）：</p>
 * <ul>
 *     <li>行级归属列 {@code account_id}（BINARY(16)）由 {@link com.ruanzh.user.provider.UserScopeProvider}
 *         在 SQL 层强制注入 {@code account_id = 当前登录账户}——即使 superAdmin /
 *         dataScope=ALL 也只看到自己的行（无超管例外）；</li>
 *     <li>INSERT 时由 {@link UserOwnedInsertListener} 自动回填 {@code accountId = 当前登录账户}；
 *         无登录上下文时抛 {@code BusinessException} 失败关闭，绝不写 null；</li>
 *     <li>认证上下文（{@code SystemContext.isAuthentication}）与内部查询
 *         （{@code SystemContext.isInternalQuery}）跳过 provider 过滤（API Key 验签查 key 等场景）。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class UserOwnedEntity extends BaseEntity {

    /** 归属账户 ID（BINARY(16)，对应 account_id 列）。 */
    @Schema(description = "归属账户ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;
}
