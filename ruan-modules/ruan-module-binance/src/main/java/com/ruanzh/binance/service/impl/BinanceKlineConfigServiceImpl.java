package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceKlineConfig;
import com.ruanzh.binance.dao.BinanceKlineConfigMapper;
import com.ruanzh.binance.service.BinanceKlineConfigService;
import org.springframework.stereotype.Service;

/**
 * Binance K线同步配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceKlineConfigServiceImpl extends ServiceImpl<BinanceKlineConfigMapper, BinanceKlineConfig>  implements BinanceKlineConfigService{

}
