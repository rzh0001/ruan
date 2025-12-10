package com.ruanzh.binance.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.binance.connector.client.SpotClient;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.binance.entity.BinanceKline;
import com.ruanzh.binance.entity.BinanceSymbol;
import com.ruanzh.binance.entity.table.BinanceKlineTableDef;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Binance 公开数据同步服务
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BinancePublicDataSyncService {

    private final SpotClient publicSpotClient;
    private final BinanceSymbolService binanceSymbolService;
    private final BinanceKlineService binanceKlineService;

    /**
     * 同步交易对信息
     *
     * @return 同步结果
     */
    @Transactional(rollbackFor = Exception.class)
    public com.ruanzh.binance.entity.dto.SyncResult syncSymbols() {
        log.info("开始同步交易对信息...");
        com.ruanzh.binance.entity.dto.SyncResult syncResult = new com.ruanzh.binance.entity.dto.SyncResult();

        String result = publicSpotClient.createMarket().exchangeInfo(new LinkedHashMap<>());
        JSONObject jsonObject = JSONUtil.parseObj(result);
        JSONArray symbols = jsonObject.getJSONArray("symbols");

        if (CollUtil.isEmpty(symbols)) {
            log.warn("未获取到交易对信息");
            return syncResult;
        }

        List<BinanceSymbol> symbolList = new ArrayList<>();
        for (int i = 0; i < symbols.size(); i++) {
            JSONObject symbolObj = symbols.getJSONObject(i);
            String symbol = symbolObj.getStr("symbol");
            String status = symbolObj.getStr("status");
            String baseAsset = symbolObj.getStr("baseAsset");
            String quoteAsset = symbolObj.getStr("quoteAsset");

            BinanceSymbol binanceSymbol = new BinanceSymbol();
            binanceSymbol.setSymbol(symbol);
            binanceSymbol.setStatus(status);
            binanceSymbol.setBaseAsset(baseAsset);
            binanceSymbol.setQuoteAsset(quoteAsset);
            // 默认启用 TRADING 状态的交易对
            binanceSymbol.setIsActive("TRADING".equals(status) ? 1 : 0);

            symbolList.add(binanceSymbol);
        }

        // 批量保存或更新
        // 这里简单处理，先查询已存在的，然后更新或插入
        // 实际生产中可能需要更复杂的逻辑，比如不覆盖某些手动修改的字段

        // 获取库中已有的
        List<BinanceSymbol> existingSymbols = binanceSymbolService.list();
        Map<String, BinanceSymbol> existingMap = existingSymbols.stream()
                .collect(Collectors.toMap(BinanceSymbol::getSymbol, e -> e));

        List<BinanceSymbol> toSave = new ArrayList<>();
        List<BinanceSymbol> toUpdate = new ArrayList<>();

        for (BinanceSymbol newSymbol : symbolList) {
            if (existingMap.containsKey(newSymbol.getSymbol())) {
                BinanceSymbol existing = existingMap.get(newSymbol.getSymbol());
                // Check if changes are needed to avoid unnecessary updates
                boolean changed = false;
                if (!existing.getStatus().equals(newSymbol.getStatus())) {
                    existing.setStatus(newSymbol.getStatus());
                    changed = true;
                }
                // Update other fields if necessary...

                if (changed) {
                    toUpdate.add(existing);
                }
            } else {
                toSave.add(newSymbol);
            }
        }

        if (CollUtil.isNotEmpty(toSave)) {
            binanceSymbolService.saveBatch(toSave);
            syncResult.setAdded(toSave);
        }
        if (CollUtil.isNotEmpty(toUpdate)) {
            binanceSymbolService.updateBatch(toUpdate);
            syncResult.setUpdated(toUpdate);
        }

        log.info("交易对同步完成，新增: {}, 更新: {}", toSave.size(), toUpdate.size());
        return syncResult;
    }

    /**
     * 同步 K 线数据 (基础方法)
     *
     * @param symbol    交易对
     * @param interval  K 线间隔
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param limit     数量
     * @return 同步到的 K 线数据列表
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BinanceKline> syncKLines(String symbol,
            String interval,
            Long startTime,
            Long endTime,
            Integer limit) {
        // log.info("同步 K 线: {}, {}, start: {}, end: {}, limit: {}", symbol, interval,
        // startTime, endTime, limit);
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("symbol", symbol);
        parameters.put("interval", interval);
        if (startTime != null) {
            parameters.put("startTime", startTime);
        }
        if (endTime != null) {
            parameters.put("endTime", endTime);
        }
        if (limit != null) {
            parameters.put("limit", limit);
        }

        String result = publicSpotClient.createMarket().klines(parameters);
        JSONArray klines = JSONUtil.parseArray(result);

        if (CollUtil.isEmpty(klines)) {
            // log.warn("未获取到 K 线数据: {}", symbol);
            return new ArrayList<>();
        }

        List<BinanceKline> klineList = new ArrayList<>();
        for (int i = 0; i < klines.size(); i++) {
            JSONArray kline = klines.getJSONArray(i);
            Long openTimeMs = kline.getLong(0);
            Long closeTimeMs = kline.getLong(6);

            BinanceKline binanceKline = new BinanceKline();
            binanceKline.setSymbol(symbol);
            binanceKline.setInterval(interval);
            // 将毫秒时间戳转换为LocalDateTime
            binanceKline.setOpenTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(openTimeMs), ZoneId.systemDefault()));
            binanceKline.setOpenPrice(new BigDecimal(kline.getStr(1)));
            binanceKline.setHighPrice(new BigDecimal(kline.getStr(2)));
            binanceKline.setLowPrice(new BigDecimal(kline.getStr(3)));
            binanceKline.setClosePrice(new BigDecimal(kline.getStr(4)));
            binanceKline.setVolume(new BigDecimal(kline.getStr(5)));
            binanceKline
                    .setCloseTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(closeTimeMs), ZoneId.systemDefault()));
            binanceKline.setQuoteVolume(new BigDecimal(kline.getStr(7)));
            binanceKline.setTradeCount(kline.getInt(8));

            klineList.add(binanceKline);
        }

        if (CollUtil.isEmpty(klineList)) {
            return new ArrayList<>();
        }

        // 批量保存策略：先查询已存在的 ID (通过 UK: symbol, interval, open_time)
        // 使用 SaveOrUpdate 逻辑比较复杂，这里采用：
        // 1. 查出库里已有的 openTime
        // 2. 区分 Insert 和 Update
        // 注意：简单地 filter existingTimes 只会跳过已存在的，不会更新。
        // 对于由于 websocket 延迟等原因导致的可以修补的数据，或者实时数据的更新，我们需要 Update。
        // 但为了性能，大批量的历史同步通常不涉及更新（历史数据不可变）。
        // 只有最后一条可能变。

        List<LocalDateTime> openTimes = klineList.stream().map(BinanceKline::getOpenTime).collect(Collectors.toList());
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(BinanceKlineTableDef.BINANCE_KLINE.ALL_COLUMNS)
                .where(BinanceKlineTableDef.BINANCE_KLINE.SYMBOL.eq(symbol))
                .and(BinanceKlineTableDef.BINANCE_KLINE.INTERVAL.eq(interval))
                .and(BinanceKlineTableDef.BINANCE_KLINE.OPEN_TIME.in(openTimes));

        // 查出来 Map<OpenTime, BinanceKline> (包含 ID 和 Version)
        List<BinanceKline> existingList = binanceKlineService.listAs(queryWrapper, BinanceKline.class);
        Map<LocalDateTime, BinanceKline> existingMap = existingList.stream()
                .collect(Collectors.toMap(BinanceKline::getOpenTime, e -> e));

        List<BinanceKline> toInsert = new ArrayList<>();
        List<BinanceKline> toUpdate = new ArrayList<>();

        for (BinanceKline kline : klineList) {
            if (existingMap.containsKey(kline.getOpenTime())) {
                BinanceKline existing = existingMap.get(kline.getOpenTime());
                kline.setId(existing.getId());
                kline.setVersion(existing.getVersion()); // 必须设置版本号以支持乐观锁
                toUpdate.add(kline);
            } else {
                toInsert.add(kline);
            }
        }

        if (CollUtil.isNotEmpty(toInsert)) {
            binanceKlineService.saveBatch(toInsert);
        }
        if (CollUtil.isNotEmpty(toUpdate)) {
            // UpdateBatch 有性能问题吗？MyBatisFlex 的 updateBatch 还可以。
            // 或者是简单地认为历史数据不更新？
            // 为了“完整性”和“实时修正”，Update 是必要的。
            binanceKlineService.updateBatch(toUpdate);
        }

        return klineList;
    }

    /**
     * 兼容旧方法：同步最近的 K 线
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncKLines(String symbol,
            String interval,
            Integer limit) {
        List<BinanceKline> results = syncKLines(symbol, interval, null, null, limit);
        if (CollUtil.isNotEmpty(results)) {
            log.info("K 线数据同步完成: {}, {}, 条数: {}", symbol, interval, results.size());
        }
    }
}
