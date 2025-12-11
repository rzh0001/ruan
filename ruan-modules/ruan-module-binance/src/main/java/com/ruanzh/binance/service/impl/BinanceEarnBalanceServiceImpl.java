package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceEarnBalance;
import com.ruanzh.binance.dao.BinanceEarnBalanceMapper;
import com.ruanzh.binance.service.BinanceEarnBalanceService;
import org.springframework.stereotype.Service;

/**
 * 理财余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceEarnBalanceServiceImpl extends ServiceImpl<BinanceEarnBalanceMapper, BinanceEarnBalance>  implements BinanceEarnBalanceService{

}
