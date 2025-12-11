package com.ruanzh.binance.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.binance.entity.BinanceFundingBalance;

/**
 * Binance资金账户余额表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface BinanceFundingBalanceMapper extends BaseMapper<BinanceFundingBalance> {

}
