package com.ruanzh.binance.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.binance.entity.BinanceKline;
import com.ruanzh.binance.entity.BinanceKlineConfig;
import com.ruanzh.binance.entity.table.BinanceKlineConfigTableDef;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Binance K线数据完整性检查与同步服务
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BinanceKlineIntegrityService {

    private final BinanceKlineConfigService binanceKlineConfigService;
    private final BinancePublicDataSyncService binancePublicDataSyncService;

    /**
     * 执行K线同步任务
     * 逻辑:
     * 1. 如果last_check_time为空,从start_time开始同步
     * 2. 如果last_check_time不为空,从last_check_time开始继续同步
     * 3. 持续同步直到当前时间
     * 4. 每批次(1000条)保存后更新last_check_time
     */
    public void syncKlines() {
        log.info("开始执行 K 线同步任务...");

        // 查询所有启用的配置 (status = 1)
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(BinanceKlineConfigTableDef.BINANCE_KLINE_CONFIG.STATUS.eq(1));
        List<BinanceKlineConfig> configs = binanceKlineConfigService.list(queryWrapper);

        if (CollUtil.isEmpty(configs)) {
            log.info("没有启用的 K 线同步配置。");
            return;
        }

        // 并行处理所有配置
        configs.parallelStream().forEach(config -> {
            try {
                processConfig(config);
            } catch (Exception e) {
                log.error("处理 K 线配置异常: {}-{}", config.getSymbol(), config.getInterval(), e);
            }
        });

        log.info("K 线同步任务执行完成。");
    }

    /**
     * 处理单个配置的同步逻辑
     */
    @Transactional(rollbackFor = Exception.class)
    public void processConfig(BinanceKlineConfig config) {
        String symbol = config.getSymbol();
        String interval = config.getInterval();
        int limit = 1000; // 每次同步1000条

        // 确定起始时间
        LocalDateTime syncStartTime;
        if (config.getLastCheckTime() != null) {
            // 从上次同步位置继续
            syncStartTime = config.getLastCheckTime();
        } else {
            // 首次同步,从配置的起始时间开始
            syncStartTime = config.getStartTime();
        }

        // 转换为毫秒时间戳
        long startTimeMs = syncStartTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long nowMs = System.currentTimeMillis();

        // 如果已经同步到最新,跳过
        if (startTimeMs >= nowMs) {
            log.debug("{}-{} 已同步到最新", symbol, interval);
            return;
        }

        log.info("开始同步 {}-{}, 起点: {}", symbol, interval, syncStartTime);

        // 持续同步直到最新
        long currentStartMs = startTimeMs;
        int totalSynced = 0;

        while (currentStartMs < nowMs) {
            // 调用同步服务
            List<BinanceKline> klines = binancePublicDataSyncService.syncKLines(
                    symbol, interval, currentStartMs, null, limit);

            if (CollUtil.isEmpty(klines)) {
                // 没有更多数据,可能已经同步到最新
                log.info("{}-{} 没有更多数据,当前时间: {}", symbol, interval,
                        DateUtil.date(currentStartMs));
                break;
            }

            totalSynced += klines.size();

            // 获取最后一条K线的收盘时间
            BinanceKline lastKline = klines.get(klines.size() - 1);
            long lastCloseTimeMs = lastKline.getCloseTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

            // 更新配置的last_check_time
            LocalDateTime lastCheckTime = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(lastCloseTimeMs),
                    ZoneId.systemDefault());
            config.setLastCheckTime(lastCheckTime);
            binanceKlineConfigService.updateById(config);

            log.info("{}-{} 已同步 {} 条, 最新时间: {}",
                    symbol, interval, klines.size(), lastCheckTime);

            // 准备下一批次的起点(从最后一条的收盘时间+1ms开始)
            currentStartMs = lastCloseTimeMs + 1;

            // 如果最后一条已经很接近当前时间,说明已经追平
            if (lastCloseTimeMs >= nowMs - 60000) { // 1分钟buffer
                log.info("{}-{} 已追平到最新", symbol, interval);
                break;
            }
        }

        log.info("{}-{} 同步完成, 共同步 {} 条数据", symbol, interval, totalSynced);
    }
}
