package com.ruanzh.binance.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.ruanzh.binance.entity.dto.SyncResult;
import com.ruanzh.binance.service.BinanceAccountSyncService;
import com.ruanzh.binance.service.BinancePublicDataSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Binance 数据同步控制器
 *
 * @author ruanzh
 * @since 1.0
 */
@Tag(name = "Binance 数据同步")
@RestController
@RequestMapping("/api/binance/sync")
@RequiredArgsConstructor
public class BinanceSyncController {

    private final BinancePublicDataSyncService binancePublicDataSyncService;
    private final BinanceAccountSyncService binanceAccountSyncService;

    @SaIgnore
    @Operation(summary = "同步交易对信息")
    @GetMapping("/symbols")
    public void syncSymbols() {
        binancePublicDataSyncService.syncSymbols();
    }

    @SaIgnore
    @Operation(summary = "同步 K 线数据")
    @GetMapping("/klines")
    public void syncKLines(@RequestParam String symbol,
            @RequestParam String interval,
            @RequestParam(required = false) Integer limit) {
        binancePublicDataSyncService.syncKLines(symbol, interval, limit);
    }

    // ==================== 账户数据同步接口 ====================

    @SaIgnore
    @Operation(summary = "同步指定账户信息")
    @PostMapping("/account/{accountId}/info")
    public SyncResult syncAccountInfo(@PathVariable Long accountId) {
        return binanceAccountSyncService.syncAccountInfo(accountId);
    }

    @SaIgnore
    @Operation(summary = "同步指定账户余额")
    @PostMapping("/account/{accountId}/balance")
    public SyncResult syncAccountBalance(@PathVariable Long accountId) {
        return binanceAccountSyncService.syncAccountBalance(accountId);
    }

    @SaIgnore
    @Operation(summary = "同步指定账户订单")
    @PostMapping("/account/{accountId}/orders")
    public SyncResult syncOrders(@PathVariable Long accountId,
            @RequestParam(required = false) String symbol,
            @RequestParam(required = false) Long startTime,
            @RequestParam(required = false) Long endTime) {
        return binanceAccountSyncService.syncOrders(accountId, symbol, startTime, endTime);
    }

    @SaIgnore
    @Operation(summary = "同步指定账户成交记录")
    @PostMapping("/account/{accountId}/trades")
    public SyncResult syncTrades(@PathVariable Long accountId,
            @RequestParam(required = false) String symbol,
            @RequestParam(required = false) Long startTime,
            @RequestParam(required = false) Long endTime) {
        return binanceAccountSyncService.syncTrades(accountId, symbol, startTime, endTime);
    }

    @SaIgnore
    @Operation(summary = "同步所有账户数据")
    @PostMapping("/accounts/all")
    public SyncResult syncAllAccountsData() {
        return binanceAccountSyncService.syncAllAccountsData();
    }
}
