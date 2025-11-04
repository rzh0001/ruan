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
    private LocalDateTime createdTime;

    /**
     * 创建人
     */
    private Integer createdBy;

    /**
     * 更新时间
     */
    @Column(onUpdateValue = "now()")
    private LocalDateTime updatedTime;

    /**
     * 更新人
     */
    private Integer updatedBy;

    /**
     * 乐观锁
     */
    @Column(version = true)
    private Long version;
}
