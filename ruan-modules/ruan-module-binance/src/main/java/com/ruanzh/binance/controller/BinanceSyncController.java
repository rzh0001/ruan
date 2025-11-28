package com.ruanzh.binance.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.ruanzh.binance.service.BinancePublicDataSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
