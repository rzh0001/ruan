package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceFuturesBalance;
import com.ruanzh.binance.dao.BinanceFuturesBalanceMapper;
import com.ruanzh.binance.service.BinanceFuturesBalanceService;
import org.springframework.stereotype.Service;

/**
 * 合约余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceFuturesBalanceServiceImpl extends ServiceImpl<BinanceFuturesBalanceMapper, BinanceFuturesBalance>  implements BinanceFuturesBalanceService{

}
