package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceTrade;
import com.ruanzh.binance.dao.BinanceTradeMapper;
import com.ruanzh.binance.service.BinanceTradeService;
import org.springframework.stereotype.Service;

/**
 * 成交记录表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceTradeServiceImpl extends ServiceImpl<BinanceTradeMapper, BinanceTrade>  implements BinanceTradeService{

}
