package com.ruanzh.binance.entity.dto;

import com.ruanzh.binance.entity.BinanceSymbol;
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
    private List<BinanceSymbol> added = new ArrayList<>();
    private List<BinanceSymbol> updated = new ArrayList<>();
    private List<BinanceSymbol> removed = new ArrayList<>(); // Optional, if we track removals
}
