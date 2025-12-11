package com.ruanzh.binance.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.binance.connector.client.SpotClient;
import com.binance.connector.futures.client.impl.CMFuturesClientImpl;
import com.binance.connector.futures.client.impl.UMFuturesClientImpl;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.binance.entity.*;
import com.ruanzh.binance.entity.dto.SyncResult;
import com.ruanzh.binance.entity.table.*;
import com.ruanzh.binance.service.*;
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
 * Binance 账户数据同步服务实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BinanceAccountSyncServiceImpl implements BinanceAccountSyncService {

    private final BinanceAccountService binanceAccountService;
    private final BinanceSpotBalanceService binanceSpotBalanceService;
    private final BinanceMarginBalanceService binanceMarginBalanceService;
    private final BinanceFuturesBalanceService binanceFuturesBalanceService;
    private final BinanceEarnBalanceService binanceEarnBalanceService;
    private final BinanceOrderService binanceOrderService;
    private final BinanceTradeService binanceTradeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncAccountInfo(Long accountId) {
        log.info("开始同步账户信息: accountId={}", accountId);
        SyncResult syncResult = new SyncResult();

        try {
            SpotClient spotClient = binanceAccountService.createSpotClient(accountId);

            // 调用账户信息API
            Map<String, Object> parameters = new LinkedHashMap<>();
            String result = spotClient.createTrade().account(parameters);
            JSONObject accountInfo = JSONUtil.parseObj(result);

            log.info("账户信息同步成功: accountId={}, canTrade={}, canWithdraw={}, canDeposit={}",
                    accountId,
                    accountInfo.getBool("canTrade"),
                    accountInfo.getBool("canWithdraw"),
                    accountInfo.getBool("canDeposit"));

            syncResult.setSuccess(true);
            syncResult.setMessage("账户信息同步成功");
        } catch (Exception e) {
            log.error("同步账户信息失败: accountId={}", accountId, e);
            syncResult.setSuccess(false);
            syncResult.setMessage("同步失败: " + e.getMessage());
        }

        return syncResult;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncAccountBalance(Long accountId) {
        log.info("开始同步所有账户类型余额: accountId={}", accountId);
        SyncResult result = new SyncResult();
        StringBuilder summary = new StringBuilder();

        try {
            // 1. 同步现货余额
            try {
                int count = syncSpotBalance(accountId);
                summary.append("现货:").append(count).append(" ");
            } catch (Exception e) {
                log.error("同步现货余额失败: accountId={}", accountId, e);
                summary.append("现货:失败 ");
            }

            // 2. 同步杠杆余额
            try {
                int count = syncMarginBalance(accountId);
                summary.append("杠杆:").append(count).append(" ");
            } catch (Exception e) {
                log.error("同步杠杆余额失败: accountId={}", accountId, e);
                summary.append("杠杆:失败 ");
            }

            // 3. 同步合约余额
            try {
                int count = syncFuturesBalance(accountId);
                summary.append("合约:").append(count).append(" ");
            } catch (Exception e) {
                log.error("同步合约余额失败: accountId={}", accountId, e);
                summary.append("合约:失败 ");
            }

            // 4. 同步理财余额
            try {
                int count = syncEarnBalance(accountId);
                summary.append("理财:").append(count).append(" ");
            } catch (Exception e) {
                log.error("同步理财余额失败: accountId={}", accountId, e);
                summary.append("理财:失败 ");
            }

            result.setSuccess(true);
            result.setMessage("账户余额同步完成. 详情: " + summary.toString());

        } catch (Exception e) {
            log.error("同步账户余额失败: accountId={}", accountId, e);
            result.setSuccess(false);
            result.setMessage("同步失败: " + e.getMessage());
        }

        return result;
    }

    private int syncSpotBalance(Long accountId) {
        SpotClient spotClient = binanceAccountService.createSpotClient(accountId);
        Map<String, Object> parameters = new LinkedHashMap<>();
        String result = spotClient.createTrade().account(parameters);
        JSONObject accountInfo = JSONUtil.parseObj(result);
        JSONArray balances = accountInfo.getJSONArray("balances");

        List<BinanceSpotBalance> balanceList = new ArrayList<>();
        LocalDateTime snapshotTime = LocalDateTime.now();

        if (CollUtil.isNotEmpty(balances)) {
            for (int i = 0; i < balances.size(); i++) {
                JSONObject balance = balances.getJSONObject(i);
                BigDecimal free = new BigDecimal(balance.getStr("free"));
                BigDecimal locked = new BigDecimal(balance.getStr("locked"));

                if (free.compareTo(BigDecimal.ZERO) > 0 || locked.compareTo(BigDecimal.ZERO) > 0) {
                    balanceList.add(BinanceSpotBalance.builder()
                                                      .accountId(accountId)
                                                      .asset(balance.getStr("asset"))
                                                      .free(free)
                                                      .locked(locked)
                                                      .snapshotTime(snapshotTime)
                                                      .build());
                }
            }
            saveSpotBalances(accountId, balanceList);
        }
        return balanceList.size();
    }

    private int syncMarginBalance(Long accountId) {
        List<BinanceMarginBalance> balanceList = new ArrayList<>();
        try {
            SpotClient spotClient = binanceAccountService.createSpotClient(accountId);
            Map<String, Object> parameters = new LinkedHashMap<>();
            // 全仓杠杆账户
            try {
                String result = spotClient.createMargin().account(parameters);
                JSONObject accountInfo = JSONUtil.parseObj(result);
                JSONArray userAssets = accountInfo.getJSONArray("userAssets");
                LocalDateTime snapshotTime = LocalDateTime.now();

                if (CollUtil.isNotEmpty(userAssets)) {
                    for (int i = 0; i < userAssets.size(); i++) {
                        JSONObject assetObj = userAssets.getJSONObject(i);
                        BigDecimal free = new BigDecimal(assetObj.getStr("free"));
                        BigDecimal locked = new BigDecimal(assetObj.getStr("locked"));
                        BigDecimal borrowed = new BigDecimal(assetObj.getStr("borrowed"));
                        BigDecimal interest = new BigDecimal(assetObj.getStr("interest"));
                        BigDecimal netAsset = new BigDecimal(assetObj.getStr("netAsset"));

                        if (netAsset.compareTo(BigDecimal.ZERO) != 0) {
                            balanceList.add(BinanceMarginBalance.builder()
                                                                .accountId(accountId)
                                                                .asset(assetObj.getStr("asset"))
                                                                .free(free)
                                                                .locked(locked)
                                                                .borrowed(borrowed)
                                                                .interest(interest)
                                                                .netAsset(netAsset)
                                                                .isIsolated(0) // 全仓
                                                                .snapshotTime(snapshotTime)
                                                                .build());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("获取全仓杠杆账户信息失败(可能是未开通): accountId={}, error={}", accountId, e.getMessage());
            }

            saveMarginBalances(accountId, balanceList);
        } catch (Exception e) {
            log.error("同步杠杆账户余额失败: accountId={}", accountId, e);
        }
        return balanceList.size();
    }

    private int syncFuturesBalance(Long accountId) {
        List<BinanceFuturesBalance> balanceList = new ArrayList<>();
        try {
            BinanceAccount account = binanceAccountService.getById(accountId);
            LocalDateTime snapshotTime = LocalDateTime.now();

            // UDMs-M Futures (U本位合约)
            try {
                // 注意: 这里假设使用了生产环境地址, 如需测试网需修改
                UMFuturesClientImpl umClient = new UMFuturesClientImpl(account.getApiKey(), account.getSecretKey(),
                        "https://fapi.binance.com");
                String result = umClient.account().accountInformation(new LinkedHashMap<>());
                JSONObject accountInfo = JSONUtil.parseObj(result);
                JSONArray assets = accountInfo.getJSONArray("assets");

                for (int i = 0; i < assets.size(); i++) {
                    JSONObject assetObj = assets.getJSONObject(i);
                    BigDecimal walletBalance = new BigDecimal(assetObj.getStr("walletBalance"));

                    // 只保存余额大于0的资产
                    if (walletBalance.compareTo(BigDecimal.ZERO) > 0) {
                        balanceList.add(BinanceFuturesBalance.builder()
                                                             .accountId(accountId)
                                                             .futuresType("USDM")
                                                             .asset(assetObj.getStr("asset"))
                                                             .balance(walletBalance)
                                                             .crossWalletBalance(new BigDecimal(assetObj.getStr("crossWalletBalance")))
                                                             .crossUnPnl(new BigDecimal(assetObj.getStr("crossUnPnl")))
                                                             .availableBalance(new BigDecimal(assetObj.getStr("availableBalance")))
                                                             .maxWithdrawAmount(new BigDecimal(assetObj.getStr("maxWithdrawAmount")))
                                                             .snapshotTime(snapshotTime)
                                                             .build());
                    }
                }
            } catch (Exception e) {
                log.warn("获取U本位合约账户信息失败: accountId={}, error={}", accountId, e.getMessage());
            }

            // COIN-M Futures (币本位合约)
            try {
                CMFuturesClientImpl cmClient = new CMFuturesClientImpl(account.getApiKey(), account.getSecretKey(),
                        "https://dapi.binance.com");
                String result = cmClient.account().accountInformation(new LinkedHashMap<>());
                JSONObject accountInfo = JSONUtil.parseObj(result);
                JSONArray assets = accountInfo.getJSONArray("assets");

                for (int i = 0; i < assets.size(); i++) {
                    JSONObject assetObj = assets.getJSONObject(i);
                    BigDecimal walletBalance = new BigDecimal(assetObj.getStr("walletBalance"));

                    if (walletBalance.compareTo(BigDecimal.ZERO) > 0) {
                        balanceList.add(BinanceFuturesBalance.builder()
                                                             .accountId(accountId)
                                                             .futuresType("COINM")
                                                             .asset(assetObj.getStr("asset"))
                                                             .balance(walletBalance)
                                                             .crossWalletBalance(new BigDecimal(assetObj.getStr("crossWalletBalance")))
                                                             .crossUnPnl(new BigDecimal(assetObj.getStr("crossUnPnl")))
                                                             .availableBalance(new BigDecimal(assetObj.getStr("availableBalance")))
                                                             .maxWithdrawAmount(new BigDecimal(assetObj.getStr("maxWithdrawAmount")))
                                                             .snapshotTime(snapshotTime)
                                                             .build());
                    }
                }
            } catch (Exception e) {
                log.warn("获取币本位合约账户信息失败: accountId={}, error={}", accountId, e.getMessage());
            }

            saveFuturesBalances(accountId, balanceList);
        } catch (Exception e) {
            log.error("同步合约账户余额失败: accountId={}", accountId, e);
        }
        return balanceList.size();
    }

    private int syncEarnBalance(Long accountId) {
        List<BinanceEarnBalance> balanceList = new ArrayList<>();
        try {
            SpotClient spotClient = binanceAccountService.createSpotClient(accountId);
            Map<String, Object> parameters = new LinkedHashMap<>();
            LocalDateTime snapshotTime = LocalDateTime.now();

            try {
                // 获取活期理财持仓
                String result = spotClient.createSimpleEarn().flexibleProductPosition(parameters);
                JSONObject jsonResult = JSONUtil.parseObj(result);
                JSONArray rows = jsonResult.getJSONArray("rows");

                if (CollUtil.isNotEmpty(rows)) {
                    for (int i = 0; i < rows.size(); i++) {
                        JSONObject row = rows.getJSONObject(i);
                        BigDecimal totalAmount = new BigDecimal(row.getStr("totalAmount"));

                        if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
                            balanceList.add(BinanceEarnBalance.builder()
                                                              .accountId(accountId)
                                                              .asset(row.getStr("asset"))
                                                              .totalAmount(totalAmount)
                                                              .collateralAmount(new BigDecimal(row.getStr("collateralAmount")))
                                                              .lockedAmount(BigDecimal.ZERO) // 活期无锁定
                                                              .flexibleAmount(totalAmount) // 活期全为flexible
                                                              .productType("SimpleEarnFlexible")
                                                              .snapshotTime(snapshotTime)
                                                              .build());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("获取理财账户信息失败: accountId={}, error={}", accountId, e.getMessage());
            }

            saveEarnBalances(accountId, balanceList);
        } catch (Exception e) {
            log.error("同步理财账户余额失败: accountId={}", accountId, e);
        }
        return balanceList.size();
    }

    private void saveSpotBalances(Long accountId,
                                  List<BinanceSpotBalance> balanceList) {
        if (CollUtil.isNotEmpty(balanceList)) {
            // 删除旧数据
            QueryWrapper deleteWrapper = QueryWrapper.create()
                                                     .where(BinanceSpotBalanceTableDef.BINANCE_SPOT_BALANCE.ACCOUNT_ID.eq(accountId));
            binanceSpotBalanceService.remove(deleteWrapper);
            // 插入新数据
            binanceSpotBalanceService.saveBatch(balanceList);
        }
    }

    private void saveMarginBalances(Long accountId,
                                    List<BinanceMarginBalance> balanceList) {
        if (CollUtil.isNotEmpty(balanceList)) {
            // 删除旧数据
            QueryWrapper deleteWrapper = QueryWrapper.create()
                                                     .where(BinanceMarginBalanceTableDef.BINANCE_MARGIN_BALANCE.ACCOUNT_ID.eq(accountId));
            binanceMarginBalanceService.remove(deleteWrapper);
            // 插入新数据
            binanceMarginBalanceService.saveBatch(balanceList);
        }
    }

    private void saveFuturesBalances(Long accountId,
                                     List<BinanceFuturesBalance> balanceList) {
        if (CollUtil.isNotEmpty(balanceList)) {
            // 删除旧数据
            QueryWrapper deleteWrapper = QueryWrapper.create()
                                                     .where(BinanceFuturesBalanceTableDef.BINANCE_FUTURES_BALANCE.ACCOUNT_ID.eq(accountId));
            binanceFuturesBalanceService.remove(deleteWrapper);
            // 插入新数据
            binanceFuturesBalanceService.saveBatch(balanceList);
        }
    }

    private void saveEarnBalances(Long accountId,
                                  List<BinanceEarnBalance> balanceList) {
        if (CollUtil.isNotEmpty(balanceList)) {
            // 删除旧数据
            QueryWrapper deleteWrapper = QueryWrapper.create()
                                                     .where(BinanceEarnBalanceTableDef.BINANCE_EARN_BALANCE.ACCOUNT_ID.eq(accountId));
            binanceEarnBalanceService.remove(deleteWrapper);
            // 插入新数据
            binanceEarnBalanceService.saveBatch(balanceList);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncOrders(Long accountId,
                                 String symbol,
                                 Long startTime,
                                 Long endTime) {
        log.info("开始同步订单数据: accountId={}, symbol={}, startTime={}, endTime={}",
                accountId, symbol, startTime, endTime);
        SyncResult syncResult = new SyncResult();

        try {
            // allOrders API 需要 symbol 参数
            if (symbol == null || symbol.isEmpty()) {
                log.warn("同步订单需要指定symbol参数");
                syncResult.setSuccess(false);
                syncResult.setMessage("同步订单需要指定symbol参数");
                return syncResult;
            }

            SpotClient spotClient = binanceAccountService.createSpotClient(accountId);

            Map<String, Object> parameters = new LinkedHashMap<>();
            parameters.put("symbol", symbol);
            if (startTime != null) {
                parameters.put("startTime", startTime);
            }
            if (endTime != null) {
                parameters.put("endTime", endTime);
            }

            // 调用查询所有订单API
            String result = spotClient.createTrade().getOrders(parameters);
            JSONArray orders = JSONUtil.parseArray(result);

            if (CollUtil.isEmpty(orders)) {
                log.info("未获取到订单数据: accountId={}, symbol={}", accountId, symbol);
                syncResult.setSuccess(true);
                syncResult.setMessage("未获取到订单数据");
                return syncResult;
            }

            List<BinanceOrder> orderList = new ArrayList<>();
            for (int i = 0; i < orders.size(); i++) {
                JSONObject orderObj = orders.getJSONObject(i);

                BinanceOrder order = BinanceOrder.builder()
                                                 .accountId(accountId)
                                                 .symbol(orderObj.getStr("symbol"))
                                                 .orderId(orderObj.getLong("orderId"))
                                                 .clientOrderId(orderObj.getStr("clientOrderId"))
                                                 .price(new BigDecimal(orderObj.getStr("price")))
                                                 .origQty(new BigDecimal(orderObj.getStr("origQty")))
                                                 .executedQty(new BigDecimal(orderObj.getStr("executedQty")))
                                                 .cumulativeQuoteQty(new BigDecimal(orderObj.getStr("cumulativeQuoteQty")))
                                                 .status(orderObj.getStr("status"))
                                                 .timeInForce(orderObj.getStr("timeInForce"))
                                                 .type(orderObj.getStr("type"))
                                                 .side(orderObj.getStr("side"))
                                                 .stopPrice(orderObj.getStr("stopPrice") != null ? new BigDecimal(orderObj.getStr("stopPrice"))
                                                         : null)
                                                 .icebergQty(
                                                         orderObj.getStr("icebergQty") != null ? new BigDecimal(orderObj.getStr("icebergQty"))
                                                                 : null)
                                                 .orderTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(orderObj.getLong("time")),
                                                         ZoneId.systemDefault()))
                                                 .updateTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(orderObj.getLong("updateTime")),
                                                         ZoneId.systemDefault()))
                                                 .isWorking(orderObj.getBool("isWorking") ? 1 : 0)
                                                 .origQuoteOrderQty(orderObj.getStr("origQuoteOrderQty") != null
                                                         ? new BigDecimal(orderObj.getStr("origQuoteOrderQty"))
                                                         : null)
                                                 .build()
                        ;

                orderList.add(order);
            }

            // 批量保存或更新订单
            List<Long> orderIds = orderList.stream().map(BinanceOrder::getOrderId).collect(Collectors.toList());
            QueryWrapper queryWrapper = QueryWrapper.create()
                                                    .where(BinanceOrderTableDef.BINANCE_ORDER.ORDER_ID.in(orderIds));
            List<BinanceOrder> existingOrders = binanceOrderService.list(queryWrapper);
            Map<Long, BinanceOrder> existingMap = existingOrders.stream()
                                                                .collect(Collectors.toMap(BinanceOrder::getOrderId, e -> e));

            List<BinanceOrder> toInsert = new ArrayList<>();
            List<BinanceOrder> toUpdate = new ArrayList<>();

            for (BinanceOrder order : orderList) {
                if (existingMap.containsKey(order.getOrderId())) {
                    BinanceOrder existing = existingMap.get(order.getOrderId());
                    order.setId(existing.getId());
                    order.setVersion(existing.getVersion());
                    toUpdate.add(order);
                } else {
                    toInsert.add(order);
                }
            }

            if (CollUtil.isNotEmpty(toInsert)) {
                binanceOrderService.saveBatch(toInsert);
                syncResult.setAdded(toInsert);
            }
            if (CollUtil.isNotEmpty(toUpdate)) {
                binanceOrderService.updateBatch(toUpdate);
                syncResult.setUpdated(toUpdate);
            }

            log.info("订单数据同步完成: accountId={}, symbol={}, 新增={}, 更新={}",
                    accountId, symbol, toInsert.size(), toUpdate.size());
            syncResult.setSuccess(true);
            syncResult.setMessage(String.format("订单同步成功,新增 %d 条,更新 %d 条", toInsert.size(), toUpdate.size()));

        } catch (Exception e) {
            log.error("同步订单数据失败: accountId={}, symbol={}", accountId, symbol, e);
            syncResult.setSuccess(false);
            syncResult.setMessage("同步失败: " + e.getMessage());
        }

        return syncResult;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncTrades(Long accountId,
                                 String symbol,
                                 Long startTime,
                                 Long endTime) {
        log.info("开始同步成交记录: accountId={}, symbol={}, startTime={}, endTime={}",
                accountId, symbol, startTime, endTime);
        SyncResult syncResult = new SyncResult();

        try {
            // myTrades API 需要 symbol 参数
            if (symbol == null || symbol.isEmpty()) {
                log.warn("同步成交记录需要指定symbol参数");
                syncResult.setSuccess(false);
                syncResult.setMessage("同步成交记录需要指定symbol参数");
                return syncResult;
            }

            SpotClient spotClient = binanceAccountService.createSpotClient(accountId);

            Map<String, Object> parameters = new LinkedHashMap<>();
            parameters.put("symbol", symbol);
            if (startTime != null) {
                parameters.put("startTime", startTime);
            }
            if (endTime != null) {
                parameters.put("endTime", endTime);
            }

            // 调用查询账户成交历史API
            String result = spotClient.createTrade().myTrades(parameters);
            JSONArray trades = JSONUtil.parseArray(result);

            if (CollUtil.isEmpty(trades)) {
                log.info("未获取到成交记录: accountId={}, symbol={}", accountId, symbol);
                syncResult.setSuccess(true);
                syncResult.setMessage("未获取到成交记录");
                return syncResult;
            }

            List<BinanceTrade> tradeList = new ArrayList<>();
            for (int i = 0; i < trades.size(); i++) {
                JSONObject tradeObj = trades.getJSONObject(i);

                BinanceTrade trade = BinanceTrade.builder()
                                                 .accountId(accountId)
                                                 .symbol(tradeObj.getStr("symbol"))
                                                 .tradeId(tradeObj.getLong("id"))
                                                 .orderId(tradeObj.getLong("orderId"))
                                                 .price(new BigDecimal(tradeObj.getStr("price")))
                                                 .qty(new BigDecimal(tradeObj.getStr("qty")))
                                                 .quoteQty(new BigDecimal(tradeObj.getStr("quoteQty")))
                                                 .commission(new BigDecimal(tradeObj.getStr("commission")))
                                                 .commissionAsset(tradeObj.getStr("commissionAsset"))
                                                 .tradeTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(tradeObj.getLong("time")),
                                                         ZoneId.systemDefault()))
                                                 .isBuyer(tradeObj.getBool("isBuyer") ? 1 : 0)
                                                 .isMaker(tradeObj.getBool("isMaker") ? 1 : 0)
                                                 .isBestMatch(tradeObj.getBool("isBestMatch") ? 1 : 0)
                                                 .build()
                        ;

                tradeList.add(trade);
            }

            // 批量保存或更新成交记录
            List<Long> tradeIds = tradeList.stream().map(BinanceTrade::getTradeId).collect(Collectors.toList());
            QueryWrapper queryWrapper = QueryWrapper.create()
                                                    .where(BinanceTradeTableDef.BINANCE_TRADE.TRADE_ID.in(tradeIds));
            List<BinanceTrade> existingTrades = binanceTradeService.list(queryWrapper);
            Map<Long, BinanceTrade> existingMap = existingTrades.stream()
                                                                .collect(Collectors.toMap(BinanceTrade::getTradeId, e -> e));

            List<BinanceTrade> toInsert = new ArrayList<>();
            List<BinanceTrade> toUpdate = new ArrayList<>();

            for (BinanceTrade trade : tradeList) {
                if (existingMap.containsKey(trade.getTradeId())) {
                    BinanceTrade existing = existingMap.get(trade.getTradeId());
                    trade.setId(existing.getId());
                    trade.setVersion(existing.getVersion());
                    toUpdate.add(trade);
                } else {
                    toInsert.add(trade);
                }
            }

            if (CollUtil.isNotEmpty(toInsert)) {
                binanceTradeService.saveBatch(toInsert);
                syncResult.setAdded(toInsert);
            }
            if (CollUtil.isNotEmpty(toUpdate)) {
                binanceTradeService.updateBatch(toUpdate);
                syncResult.setUpdated(toUpdate);
            }

            log.info("成交记录同步完成: accountId={}, symbol={}, 新增={}, 更新={}",
                    accountId, symbol, toInsert.size(), toUpdate.size());
            syncResult.setSuccess(true);
            syncResult.setMessage(String.format("成交记录同步成功,新增 %d 条,更新 %d 条", toInsert.size(), toUpdate.size()));

        } catch (Exception e) {
            log.error("同步成交记录失败: accountId={}, symbol={}", accountId, symbol, e);
            syncResult.setSuccess(false);
            syncResult.setMessage("同步失败: " + e.getMessage());
        }

        return syncResult;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SyncResult syncAllAccountsData() {
        log.info("开始同步所有账户数据...");
        SyncResult syncResult = new SyncResult();
        List<String> successAccounts = new ArrayList<>();
        List<String> failedAccounts = new ArrayList<>();

        try {
            List<BinanceAccount> activeAccounts = binanceAccountService.listActiveAccounts();

            if (CollUtil.isEmpty(activeAccounts)) {
                log.warn("没有启用的账户");
                syncResult.setSuccess(true);
                syncResult.setMessage("没有启用的账户");
                return syncResult;
            }

            log.info("找到 {} 个启用的账户", activeAccounts.size());

            for (BinanceAccount account : activeAccounts) {
                try {
                    log.info("同步账户数据: accountId={}, accountName={}", account.getId(), account.getAccountName());

                    // 同步余额
                    syncAccountBalance(account.getId());

                    // 注意: 订单和成交记录同步需要指定symbol参数,这里暂不同步
                    // 如需同步订单和成交记录,请使用指定symbol的接口

                    successAccounts.add(account.getAccountName());
                    log.info("账户余额同步成功: accountName={}", account.getAccountName());

                } catch (Exception e) {
                    failedAccounts.add(account.getAccountName());
                    log.error("账户数据同步失败: accountId={}, accountName={}",
                            account.getId(), account.getAccountName(), e);
                }
            }

            syncResult.setSuccess(true);
            syncResult.setMessage(String.format("全量同步完成,成功 %d 个账户,失败 %d 个账户 (仅同步余额)",
                    successAccounts.size(), failedAccounts.size()));

            if (!failedAccounts.isEmpty()) {
                log.warn("以下账户同步失败: {}", failedAccounts);
            }

        } catch (Exception e) {
            log.error("同步所有账户数据失败", e);
            syncResult.setSuccess(false);
            syncResult.setMessage("同步失败: " + e.getMessage());
        }

        return syncResult;
    }
}
