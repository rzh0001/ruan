package com.ruanzh.binance.task;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.ruanzh.binance.entity.dto.SyncResult;
import com.ruanzh.binance.service.BinancePublicDataSyncService;
import com.ruanzh.job.util.AbstractQuartzJob;
import com.ruanzh.message.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Binance 交易对同步任务
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component("binanceSymbolSyncTask")
@RequiredArgsConstructor
public class BinanceSymbolSyncTask extends AbstractQuartzJob {

    private final BinancePublicDataSyncService binancePublicDataSyncService;
    private final EmailService emailService;

    @Override
    protected void execute() {
        SyncResult result = binancePublicDataSyncService.syncSymbols();

        if (CollUtil.isNotEmpty(result.getAdded()) || CollUtil.isNotEmpty(result.getUpdated())) {
            sendNotificationEmail(result);
        } else {
            log.info("交易对无变化,不发送通知。");
        }
    }

    @Override
    protected String getTaskName() {
        return "Binance 交易对同步任务";
    }

    /**
     * 发送通知邮件
     */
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