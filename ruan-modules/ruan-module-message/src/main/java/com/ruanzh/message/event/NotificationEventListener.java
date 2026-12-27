package com.ruanzh.message.event;

import com.ruanzh.message.service.impl.NotificationServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 通知投递事件监听器：业务事务 AFTER_COMMIT 后在 applicationTaskExecutor 异步执行。
 * 所有异常只记录 warn（含完整堆栈），绝不回传/回滚已提交的主业务。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationServiceImpl notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotificationPublish(NotificationPublishEvent event) {
        boolean traceSet = false;
        try {
            if (event.traceId() != null && MDC.get("traceId") == null) {
                MDC.put("traceId", event.traceId());
                traceSet = true;
            }
            notificationService.deliverAfterCommit(event);
        } catch (Exception e) {
            log.warn("[通知] AFTER_COMMIT 异步投递失败（已忽略，不影响主业务）: eventKey={}",
                    event != null ? event.resolvedEventKey() : null, e);
        } finally {
            if (traceSet) {
                MDC.remove("traceId");
            }
        }
    }
}
