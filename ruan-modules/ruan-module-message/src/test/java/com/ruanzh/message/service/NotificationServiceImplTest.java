package com.ruanzh.message.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.vo.NotificationVO;
import com.ruanzh.message.event.NotificationPublishEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceImplTest {

    @Mock
    private SysNotificationMapper mapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private NotificationServiceImpl service;
    private UUID accountA;
    private UUID accountB;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(mapper, eventPublisher);
        accountA = UUID.randomUUID();
        accountB = UUID.randomUUID();
        loginAs(accountA, false);
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private static void loginAs(UUID id, boolean superAdmin) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        account.setSuperAdmin(superAdmin);
        account.setDataScope(superAdmin ? 1 : 4);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void publishPublishesEventWithResolvedKeyAndTrace() {
        NotificationPublishCommand cmd = command(List.of(accountA), "event-key-1");
        service.publish(cmd);
        ArgumentCaptor<NotificationPublishEvent> captor = ArgumentCaptor.forClass(NotificationPublishEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals("event-key-1", captor.getValue().resolvedEventKey());
        assertEquals(cmd, captor.getValue().command());

        service.publish(new NotificationPublishCommand(List.of(accountA), "pm", "pm.a.b", "标题",
                null, null, null, null, null, null, null, null));
        verify(eventPublisher, times(2)).publishEvent(captor.capture());
        assertNotNull(captor.getValue().resolvedEventKey());
        assertThrows(com.ruanzh.web.exception.BusinessException.class, () -> service.publish(null));
    }

    @Test
    void deliverExpandsRecipientsAndDeduplicatesByRecipientAndEventKey() {
        NotificationPublishCommand cmd = new NotificationPublishCommand(List.of(accountA, accountB),
                "pm", "pm.task.assigned", "你被指派", "摘要", "task", null, "/pm/task/1", null,
                Map.of("projectKey", "PRJ"), "shared-key", null);
        // 第一人未存在（0）→ 插入；第二人已存在（1）→ 不插入
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L, 1L);
        when(mapper.insert(any(SysNotification.class))).thenReturn(1);

        int delivered = service.deliverAfterCommit(new NotificationPublishEvent(cmd, "shared-key", null));
        assertEquals(1, delivered);
        ArgumentCaptor<SysNotification> captor = ArgumentCaptor.forClass(SysNotification.class);
        verify(mapper, times(1)).insert(captor.capture());
        SysNotification row = captor.getValue();
        assertEquals(accountA, row.getRecipientId());
        assertEquals("shared-key", row.getEventKey());
        assertEquals(0, row.getReadStatus());
        assertEquals("{\"projectKey\":\"PRJ\"}", row.getPayloadJson());
        assertEquals(0L, row.getDeleteTime());
        assertTrue(row.getId().toString().contains("-7") || versionNibble(row.getId()) == 7);
    }

    @Test
    void deliverRunsAsInternalAndIgnoresDuplicateKeyAndSingleRecipientFailure() {
        NotificationPublishCommand cmd = command(List.of(accountA, accountB), "key-x");
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            assertTrue(SystemContext.isInternalQuery(), "发布幂等查询必须在 SystemContext.runAsInternal 内");
            return 0L;
        });
        when(mapper.insert(any(SysNotification.class)))
                .thenThrow(new DuplicateKeyException("dup"))
                .thenThrow(new RuntimeException("db down"));
        // 两个接收人都失败，不向外抛异常（失败只 warn，不回滚主业务）
        int delivered = service.deliverAfterCommit(new NotificationPublishEvent(cmd, "key-x", null));
        assertEquals(0, delivered);
        verify(mapper, times(2)).insert(any(SysNotification.class));
    }

    @Test
    void pageAndUnreadCountForceCurrentRecipientEvenForAdmin() {
        loginAs(accountA, true);
        Page<SysNotification> page = new Page<>(1, 10, 0L);
        when(mapper.paginate(any(Page.class), any(QueryWrapper.class))).thenAnswer(inv -> {
            Page<SysNotification> p = inv.getArgument(0);
            p.setRecords(List.of());
            return p;
        });
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(3L);

        Page<NotificationVO> result = service.pageMyNotifications(
                new NotificationQueryDto(null, 500, "pm", 0));
        assertEquals(100, result.getPageSize(), "pageSize 上限收敛到 100");
        ArgumentCaptor<QueryWrapper> pageWrapper = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).paginate(any(Page.class), pageWrapper.capture());
        assertTrue(pageWrapper.getValue().toSQL().contains("recipient_id"));

        long unread = service.unreadCount("pm");
        assertEquals(3L, unread);
        ArgumentCaptor<QueryWrapper> countWrapper = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectCountByQuery(countWrapper.capture());
        assertTrue(countWrapper.getValue().toSQL().contains("recipient_id"));
    }

    @Test
    void pageDefaultsToSize20WhenOmitted() {
        when(mapper.paginate(any(Page.class), any(QueryWrapper.class))).thenAnswer(inv -> {
            Page<SysNotification> p = inv.getArgument(0);
            p.setRecords(List.of());
            return p;
        });
        service.pageMyNotifications(new NotificationQueryDto(null, null, null, null));
        ArgumentCaptor<Page<SysNotification>> captor = ArgumentCaptor.forClass(Page.class);
        verify(mapper).paginate(captor.capture(), any(QueryWrapper.class));
        assertEquals(1, captor.getValue().getPageNumber());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void unreadCountZeroWhenMapperReturnsZero() {
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertEquals(0L, service.unreadCount(null));
    }

    @Test
    void markReadOptimisticLockSuccessConflictAndForbiddenId() {
        when(mapper.updateByQuery(any(SysNotification.class), any(QueryWrapper.class))).thenReturn(1);
        service.markRead(UUID.randomUUID(), 2L);
        verify(mapper).updateByQuery(any(SysNotification.class), any(QueryWrapper.class));

        // 0 行且本人名下查不到（他人 id / 不存在 id）→ 404
        when(mapper.updateByQuery(any(SysNotification.class), any(QueryWrapper.class))).thenReturn(0);
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertBizCode(ErrorCode.NOT_FOUND.getCode(), () -> service.markRead(UUID.randomUUID(), 0L));

        // 0 行但本人名下存在（version 已变）→ 409
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        assertBizCode(ErrorCode.CONFLICT.getCode(), () -> service.markRead(UUID.randomUUID(), 0L));

        assertBizCode(ErrorCode.BAD_REQUEST.getCode(), () -> service.markRead(UUID.randomUUID(), null));
        assertBizCode(ErrorCode.BAD_REQUEST.getCode(), () -> service.markRead(null, 1L));
    }

    @Test
    void markAllReadAndDeleteBehaveByRecipientAndVersion() {
        when(mapper.updateByQuery(any(SysNotification.class), any(QueryWrapper.class))).thenReturn(4);
        assertEquals(4L, service.markAllRead("pm"));

        when(mapper.deleteByQuery(any(QueryWrapper.class))).thenReturn(1);
        service.deleteMyNotification(UUID.randomUUID(), 0L);

        when(mapper.deleteByQuery(any(QueryWrapper.class))).thenReturn(0);
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertBizCode(ErrorCode.NOT_FOUND.getCode(), () -> service.deleteMyNotification(UUID.randomUUID(), 0L));
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        assertBizCode(ErrorCode.CONFLICT.getCode(), () -> service.deleteMyNotification(UUID.randomUUID(), 0L));
        assertBizCode(ErrorCode.BAD_REQUEST.getCode(), () -> service.deleteMyNotification(UUID.randomUUID(), null));
    }

    @Test
    void categoryOverlongRejectedAndUnauthenticatedRejected() {
        assertBizCode(ErrorCode.BAD_REQUEST.getCode(), () -> service.unreadCount("c".repeat(33)));
        assertBizCode(ErrorCode.BAD_REQUEST.getCode(), () -> service.markAllRead("c".repeat(33)));
        LoginAccountContext.clear();
        assertBizCode(ErrorCode.UNAUTHORIZED.getCode(), () -> service.unreadCount(null));
    }

    private static int versionNibble(UUID uuid) {
        return (int) ((uuid.getMostSignificantBits() >> 12) & 0xF);
    }

    private static NotificationPublishCommand command(List<UUID> recipients, String key) {
        return new NotificationPublishCommand(recipients, "pm", "pm.task.assigned", "标题",
                "摘要", null, null, null, null, null, key, null);
    }

    private static void assertBizCode(int expected, Runnable action) {
        com.ruanzh.web.exception.BusinessException ex =
                assertThrows(com.ruanzh.web.exception.BusinessException.class, action::run);
        assertEquals(expected, ex.getCode());
    }
}
