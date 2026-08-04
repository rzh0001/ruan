package com.ruanzh.base;
import java.util.UUID;

import com.mybatisflex.annotation.Column;
import lombok.Data;

import java.time.LocalDateTime;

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
}
