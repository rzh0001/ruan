package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceAccountBalance;
import com.ruanzh.binance.dao.BinanceAccountBalanceMapper;
import com.ruanzh.binance.service.BinanceAccountBalanceService;
import org.springframework.stereotype.Service;

/**
 * 账户余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceAccountBalanceServiceImpl extends ServiceImpl<BinanceAccountBalanceMapper, BinanceAccountBalance>  implements BinanceAccountBalanceService{

}
