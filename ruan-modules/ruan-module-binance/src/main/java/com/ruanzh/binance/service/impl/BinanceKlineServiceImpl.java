package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceKline;
import com.ruanzh.binance.dao.BinanceKlineMapper;
import com.ruanzh.binance.service.BinanceKlineService;
import org.springframework.stereotype.Service;

/**
 * K线数据表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceKlineServiceImpl extends ServiceImpl<BinanceKlineMapper, BinanceKline>  implements BinanceKlineService{

}
