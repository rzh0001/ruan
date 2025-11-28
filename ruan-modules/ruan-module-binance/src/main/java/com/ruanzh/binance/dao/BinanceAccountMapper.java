package com.ruanzh.binance.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.binance.entity.BinanceAccount;

/**
 * Binance账户表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface BinanceAccountMapper extends BaseMapper<BinanceAccount> {

}
