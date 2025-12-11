package com.ruanzh.binance.task;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.ruanzh.binance.entity.dto.SyncResult;
import com.ruanzh.binance.service.BinanceAccountSyncService;
import com.ruanzh.binance.service.BinancePublicDataSyncService;
import com.ruanzh.message.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Binance 数据同步任务
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component("binanceSyncTask")
@RequiredArgsConstructor
public class BinanceSyncTask {

    private final BinancePublicDataSyncService binancePublicDataSyncService;
    private final com.ruanzh.binance.service.BinanceKlineIntegrityService binanceKlineIntegrityService;
    private final BinanceAccountSyncService binanceAccountSyncService;
    private final EmailService emailService;

    /**
     * 同步交易对任务
     */
    public void syncSymbolsTask() {
        log.info("开始执行交易对同步任务...");
        SyncResult result = binancePublicDataSyncService.syncSymbols();

        if (CollUtil.isNotEmpty(result.getAdded()) || CollUtil.isNotEmpty(result.getUpdated())) {
            sendNotificationEmail(result);
        } else {
            log.info("交易对无变化,不发送通知。");
        }
        log.info("交易对同步任务执行完成。");
    }

    /**
     * K线数据同步任务
     * 建议配置频率: 每分钟或每5分钟执行一次
     * 逻辑: 从last_check_time继续同步,直到最新时间
     */
    public void syncKlinesTask() {
        binanceKlineIntegrityService.syncKlines();
    }

    /**
     * 账户数据同步任务
     * 建议配置频率: 每5分钟执行一次
     * 功能: 同步所有启用账户的余额数据
     */
    public void syncAccountsTask() {
        log.info("开始执行账户数据同步任务...");
        try {
            SyncResult result = binanceAccountSyncService.syncAllAccountsData();
            log.info("账户数据同步任务执行完成: {}", result.getMessage());
        } catch (Exception e) {
            log.error("账户数据同步任务执行失败", e);
        }
    }

    private void sendNotificationEmail(SyncResult result) {
        String to = "rzh0001@qq.com";
        String subject = "Binance 交易对更新通知 - " + DateUtil.formatDateTime(new Date());

        Map<String, Object> templateData = new HashMap<>();
        templateData.put("executionTime", DateUtil.now());
        templateData.put("added", result.getAdded());
        templateData.put("updated", result.getUpdated());
        templateData.put("currentYear", DateUtil.year(new Date()));

        emailService.sendTemplateEmail(to, subject, "templates/email/binance_sync_report.html", templateData);
        log.info("已发送更新通知邮件至: {}", to);
    }
}
