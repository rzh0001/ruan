package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceAccount;
import com.ruanzh.binance.dao.BinanceAccountMapper;
import com.ruanzh.binance.service.BinanceAccountService;
import org.springframework.stereotype.Service;

/**
 * Binance账户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceAccountServiceImpl extends ServiceImpl<BinanceAccountMapper, BinanceAccount>  implements BinanceAccountService{

}
