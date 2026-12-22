package com.ruanzh.orm.probe;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

/**
 * 日志表探针实体（测试专用）：{@code @Table("sys_login_log")} 映射到受保护的日志表，
 * 用于验证 {@code DeleteTimeLogicDeleteProcessor} 拒绝删除日志表（只增不改不删）。
 *
 * <p>带 deleted（@Column isLogicDelete=true）+ deleteTime，与真实日志表实体（继承 BaseEntity）一致，
 * 这样删除路径才会经过 buildLogicDeletedSet 并被拒绝。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Table("sys_login_log")
public class LogTableProbe {

    @Id(keyType = KeyType.Auto)
    @Column(value = "id")
    private Long id;

    private String loginName;

    @Column(value = "deleted", isLogicDelete = true)
    private Integer deleted;

    private Long deleteTime;
}
