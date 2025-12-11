package com.ruanzh.binance.service;

import com.binance.connector.client.SpotClient;
import com.mybatisflex.core.service.IService;
import com.ruanzh.binance.entity.BinanceAccount;

import java.util.List;

/**
 * Binance账户表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface BinanceAccountService extends IService<BinanceAccount> {

    /**
     * 获取所有启用的账户
     *
     * @return 启用的账户列表
     */
    List<BinanceAccount> listActiveAccounts();

    /**
     * 根据账户ID创建认证的SpotClient
     *
     * @param accountId 账户ID
     * @return SpotClient实例
     */
    SpotClient createSpotClient(Long accountId);
}
