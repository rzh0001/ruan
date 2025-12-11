package com.ruanzh.binance.entity.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 同步结果 DTO
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class SyncResult {
    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 消息
     */
    private String message;

    /**
     * 新增的数据
     */
    private List<?> added = new ArrayList<>();

    /**
     * 更新的数据
     */
    private List<?> updated = new ArrayList<>();

    /**
     * 删除的数据(可选)
     */
    private List<?> removed = new ArrayList<>();
}
