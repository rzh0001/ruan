package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceSymbol;
import com.ruanzh.binance.dao.BinanceSymbolMapper;
import com.ruanzh.binance.service.BinanceSymbolService;
import org.springframework.stereotype.Service;

/**
 * 交易对信息表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceSymbolServiceImpl extends ServiceImpl<BinanceSymbolMapper, BinanceSymbol>  implements BinanceSymbolService{

}
