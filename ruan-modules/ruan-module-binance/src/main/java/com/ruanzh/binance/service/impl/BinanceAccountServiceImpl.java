package com.ruanzh.binance.service.impl;

import com.binance.connector.client.SpotClient;
import com.binance.connector.client.impl.SpotClientImpl;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.config.BinanceConfig;
import com.ruanzh.binance.dao.BinanceAccountMapper;
import com.ruanzh.binance.entity.BinanceAccount;
import com.ruanzh.binance.service.BinanceAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruanzh.binance.entity.table.BinanceAccountTableDef.BINANCE_ACCOUNT;

/**
 * Binance账户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BinanceAccountServiceImpl extends ServiceImpl<BinanceAccountMapper, BinanceAccount>
        implements BinanceAccountService {

    private final BinanceConfig binanceConfig;

    @Override
    public List<BinanceAccount> listActiveAccounts() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .from(BINANCE_ACCOUNT)
                                                .where(BINANCE_ACCOUNT.IS_ACTIVE.eq(1))
                ;
        return list(queryWrapper);
    }

    @Override
    public SpotClient createSpotClient(Long accountId) {
        BinanceAccount account = getById(accountId);
        if (account == null) {
            throw new IllegalArgumentException("账户不存在: " + accountId);
        }
        if (account.getIsActive() != 1) {
            throw new IllegalArgumentException("账户未启用: " + accountId);
        }

        log.debug("为账户 {} 创建 SpotClient", account.getAccountName());
        return new SpotClientImpl(account.getApiKey(), account.getSecretKey(), binanceConfig.getBaseUrl());
    }
}
