package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceFundingBalance;
import com.ruanzh.binance.dao.BinanceFundingBalanceMapper;
import com.ruanzh.binance.service.BinanceFundingBalanceService;
import org.springframework.stereotype.Service;

/**
 * Binance资金账户余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceFundingBalanceServiceImpl extends ServiceImpl<BinanceFundingBalanceMapper, BinanceFundingBalance>  implements BinanceFundingBalanceService{

}
