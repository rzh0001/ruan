package com.ruanzh.binance.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.binance.entity.BinanceKlineConfig;

/**
 * Binance K线同步配置表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface BinanceKlineConfigMapper extends BaseMapper<BinanceKlineConfig> {

}
