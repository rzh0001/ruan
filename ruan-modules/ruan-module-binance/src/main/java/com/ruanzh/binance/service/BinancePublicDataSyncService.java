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
     */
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
            binanceSymbol.setIsActive("TRADING".equals(status));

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
     * 同步 K 线数据
     *
     * @param symbol   交易对
     * @param interval K 线间隔 (e.g., "1m", "1h", "1d")
     * @param limit    获取数量
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncKLines(String symbol, String interval, Integer limit) {
        log.info("开始同步 K 线数据: {}, interval: {}", symbol, interval);
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("symbol", symbol);
        parameters.put("interval", interval);
        if (limit != null) {
            parameters.put("limit", limit);
        }

        String result = publicSpotClient.createMarket().klines(parameters);
        JSONArray klines = JSONUtil.parseArray(result);

        if (CollUtil.isEmpty(klines)) {
            log.warn("未获取到 K 线数据: {}", symbol);
            return;
        }

        List<BinanceKline> klineList = new ArrayList<>();
        for (int i = 0; i < klines.size(); i++) {
            JSONArray kline = klines.getJSONArray(i);

            Long openTime = kline.getLong(0);

            BinanceKline binanceKline = new BinanceKline();
            binanceKline.setSymbol(symbol);
            binanceKline.setInterval(interval);
            binanceKline.setOpenTime(openTime);
            binanceKline.setOpenPrice(new BigDecimal(kline.getStr(1)));
            binanceKline.setHighPrice(new BigDecimal(kline.getStr(2)));
            binanceKline.setLowPrice(new BigDecimal(kline.getStr(3)));
            binanceKline.setClosePrice(new BigDecimal(kline.getStr(4)));
            binanceKline.setVolume(new BigDecimal(kline.getStr(5)));
            binanceKline.setCloseTime(kline.getLong(6));
            binanceKline.setQuoteVolume(new BigDecimal(kline.getStr(7)));
            binanceKline.setTradeCount(kline.getInt(8));

            klineList.add(binanceKline);
        }

        // 检查是否存在
        // 优化：批量查询已存在的 openTime
        List<Long> openTimes = klineList.stream().map(BinanceKline::getOpenTime).collect(Collectors.toList());

        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(BinanceKlineTableDef.BINANCE_KLINE.OPEN_TIME)
                .where(BinanceKlineTableDef.BINANCE_KLINE.SYMBOL.eq(symbol))
                .and(BinanceKlineTableDef.BINANCE_KLINE.INTERVAL.eq(interval))
                .and(BinanceKlineTableDef.BINANCE_KLINE.OPEN_TIME.in(openTimes));

        List<Long> existingTimes = binanceKlineService.listAs(queryWrapper, Long.class);

        List<BinanceKline> toInsert = klineList.stream()
                .filter(k -> !existingTimes.contains(k.getOpenTime()))
                .collect(Collectors.toList());

        if (CollUtil.isNotEmpty(toInsert)) {
            binanceKlineService.saveBatch(toInsert);
        }

        log.info("K 线数据同步完成: {}, 新增: {}", symbol, toInsert.size());
    }
}
