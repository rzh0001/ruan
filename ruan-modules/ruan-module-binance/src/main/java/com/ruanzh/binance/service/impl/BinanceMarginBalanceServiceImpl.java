package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceMarginBalance;
import com.ruanzh.binance.dao.BinanceMarginBalanceMapper;
import com.ruanzh.binance.service.BinanceMarginBalanceService;
import org.springframework.stereotype.Service;

/**
 * 杠杆余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceMarginBalanceServiceImpl extends ServiceImpl<BinanceMarginBalanceMapper, BinanceMarginBalance>  implements BinanceMarginBalanceService{

}
