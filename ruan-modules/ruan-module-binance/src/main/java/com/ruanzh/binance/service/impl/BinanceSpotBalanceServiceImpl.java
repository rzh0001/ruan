package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceSpotBalance;
import com.ruanzh.binance.dao.BinanceSpotBalanceMapper;
import com.ruanzh.binance.service.BinanceSpotBalanceService;
import org.springframework.stereotype.Service;

/**
 * 现货余额表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceSpotBalanceServiceImpl extends ServiceImpl<BinanceSpotBalanceMapper, BinanceSpotBalance>  implements BinanceSpotBalanceService{

}
