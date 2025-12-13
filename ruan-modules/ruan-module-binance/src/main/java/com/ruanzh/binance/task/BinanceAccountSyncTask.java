package com.ruanzh.binance.task;

import com.ruanzh.binance.entity.dto.SyncResult;
import com.ruanzh.binance.service.BinanceAccountSyncService;
import com.ruanzh.job.util.AbstractQuartzJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.springframework.stereotype.Component;

/**
 * Binance 账户数据同步任务
 * 建议配置频率: 每5分钟执行一次
 * 功能: 同步所有启用账户的余额数据
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@DisallowConcurrentExecution
@Component("binanceAccountSyncTask")
@RequiredArgsConstructor
public class BinanceAccountSyncTask extends AbstractQuartzJob {

    private final BinanceAccountSyncService binanceAccountSyncService;

    @Override
    protected void execute() {
        SyncResult result = binanceAccountSyncService.syncAllAccountsData();
        log.info("账户数据同步任务执行完成: {}", result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return "Binance 账户数据同步任务";
    }

    @Override
    protected void onError(Exception e) {
        log.error("账户数据同步任务执行失败", e);
    }
}