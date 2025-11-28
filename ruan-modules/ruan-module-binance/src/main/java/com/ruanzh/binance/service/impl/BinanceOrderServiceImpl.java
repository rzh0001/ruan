package com.ruanzh.binance.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.binance.entity.BinanceOrder;
import com.ruanzh.binance.dao.BinanceOrderMapper;
import com.ruanzh.binance.service.BinanceOrderService;
import org.springframework.stereotype.Service;

/**
 * 订单表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class BinanceOrderServiceImpl extends ServiceImpl<BinanceOrderMapper, BinanceOrder>  implements BinanceOrderService{

}
