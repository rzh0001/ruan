package com.ruanzh.binance.task;

import com.ruanzh.binance.service.BinanceKlineIntegrityService;
import com.ruanzh.job.util.AbstractQuartzJob;
import lombok.RequiredArgsConstructor;
import org.quartz.DisallowConcurrentExecution;
import org.springframework.stereotype.Component;

/**
 * Binance K线数据同步任务
 * 建议配置频率: 每分钟或每5分钟执行一次
 * 逻辑: 从last_check_time继续同步,直到最新时间
 *
 * @author ruanzh
 * @since 1.0
 */
@DisallowConcurrentExecution
@Component("binanceKlineSyncTask")
@RequiredArgsConstructor
public class BinanceKlineSyncTask extends AbstractQuartzJob {

    private final BinanceKlineIntegrityService binanceKlineIntegrityService;

    @Override
    protected void execute() {
        binanceKlineIntegrityService.syncKlines();
    }

    @Override
    protected String getTaskName() {
        return "Binance K线数据同步任务";
    }
}