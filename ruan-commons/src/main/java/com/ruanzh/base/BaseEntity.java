package com.ruanzh.base;
import java.util.UUID;

import com.mybatisflex.annotation.Column;
import com.ruanzh.orm.UuidBinaryTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实体公共基类：审计字段 + 逻辑删除双字段（{@code deleted} + {@code delete_time}）。
 *
 * <p>所有 {@code @Table} 实体统一继承本类：</p>
 * <ul>
 *     <li>{@code deleted}（TINYINT(1) NOT NULL DEFAULT 0，0=正常/1=已删除）是唯一的逻辑删除列
 *     （{@code @Column(isLogicDelete = true)}），MyBatis-Flex 内建逻辑删除：
 *     {@code deleteById/deleteByIds/deleteByQuery} 自动改写为
 *     {@code UPDATE ... SET deleted = 1 ... WHERE ... AND deleted = 0}，
 *     查询/分页/计数/按主键查询自动追加 {@code deleted = 0}；</li>
 *     <li>{@code delete_time}（BIGINT NOT NULL DEFAULT 0，正常 0/删除时写时间戳）是普通列，
 *     <strong>不参与逻辑删除判断</strong>，只用于唯一键 {@code (业务key, delete_time)} 的差分：
 *     正常行 delete_time=0，删除时与 deleted=1 一起由
 *     {@code DeleteTimeLogicDeleteProcessor} 写入当前时间戳，使删除后可重建同名/重新授权。</li>
 * </ul>
 *
 * <p>日志表实体（{@code SysLoginLog}、{@code SysOperationLog}、{@code JobLog}、
 * {@code SysPasswordHistory}）同样继承本类并带 {@code deleted}/{@code delete_time} 两列，
 * 但日志恒为 {@code deleted = 0、delete_time = 0}，不提供删除功能（只增不改不删）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class BaseEntity {
    /**
     * 创建时间
     */
    @Column(onInsertValue = "now()")
    private LocalDateTime created;

    /**
     * 创建人
     */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID createdBy;

    /**
     * 更新时间
     */
    @Column(onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updated;

    /**
     * 更新人
     */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID updatedBy;

    /**
     * 乐观锁
     */
    @Column(version = true)
    private Long version;

    /**
     * 删除标记：0=正常，1=已删除（日志表恒为 0，不提供删除功能）。
     * 唯一的逻辑删除列（@Column isLogicDelete=true）。
     */
    @Column(isLogicDelete = true)
    private Integer deleted;

    /**
     * 删除时间戳：正常行 0，删除时写当前时间戳（仅作唯一键 (业务key, delete_time) 差分，不参与逻辑删除判断）。
     * 普通列，不是逻辑删除列。
     *
     * <p>字段初始值 0L：MyBatis-Flex 只自动回填逻辑删除列（deleted），不会回填 deleteTime；
     * 而 BaseServiceImpl.save 走非 selective insert 会把 null 也写进 SQL → 必须保证新建实体
     * 初始就是 0，否则 delete_time 为 NULL 会破坏 (业务key, delete_time) 唯一键语义。</p>
     */
    private Long deleteTime = 0L;
}
