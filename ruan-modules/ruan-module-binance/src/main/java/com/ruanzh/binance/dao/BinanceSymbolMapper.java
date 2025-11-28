package com.ruanzh.binance.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.binance.entity.BinanceSymbol;

/**
 * 交易对信息表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface BinanceSymbolMapper extends BaseMapper<BinanceSymbol> {

}
