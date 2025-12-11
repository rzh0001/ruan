package com.ruanzh.binance.service;

import com.ruanzh.binance.entity.dto.SyncResult;

/**
 * Binance 账户数据同步服务
 *
 * @author ruanzh
 * @since 1.0
 */
public interface BinanceAccountSyncService {

    /**
     * 同步指定账户的基本信息
     *
     * @param accountId 账户ID
     * @return 同步结果
     */
    SyncResult syncAccountInfo(Long accountId);

    /**
     * 同步指定账户的余额
     *
     * @param accountId 账户ID
     * @return 同步结果
     */
    SyncResult syncAccountBalance(Long accountId);

    /**
     * 同步订单数据
     *
     * @param accountId 账户ID
     * @param symbol    交易对符号(可选)
     * @param startTime 开始时间(可选,毫秒时间戳)
     * @param endTime   结束时间(可选,毫秒时间戳)
     * @return 同步结果
     */
    SyncResult syncOrders(Long accountId, String symbol, Long startTime, Long endTime);

    /**
     * 同步成交记录
     *
     * @param accountId 账户ID
     * @param symbol    交易对符号(可选)
     * @param startTime 开始时间(可选,毫秒时间戳)
     * @param endTime   结束时间(可选,毫秒时间戳)
     * @return 同步结果
     */
    SyncResult syncTrades(Long accountId, String symbol, Long startTime, Long endTime);

    /**
     * 同步所有启用账户的数据(余额+最近订单+成交记录)
     *
     * @return 同步结果
     */
    SyncResult syncAllAccountsData();
}
