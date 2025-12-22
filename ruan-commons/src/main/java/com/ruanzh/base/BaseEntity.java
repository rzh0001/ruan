package com.ruanzh.base;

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
    private Long createdBy;

    /**
     * 更新时间
     */
    @Column(onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updated;

    /**
     * 更新人
     */
    private Long updatedBy;

    /**
     * 乐观锁
     */
    @Column(version = true)
    private Long version;
}
