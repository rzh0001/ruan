package com.ruanzh.message.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.context.SystemContext;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.vo.NotificationVO;
import com.ruanzh.message.event.NotificationPublishEvent;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.orm.UuidV7Generator;
import com.ruanzh.util.PageUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.slf4j.MDC;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.ruanzh.message.entity.table.SysNotificationTableDef.SYS_NOTIFICATION;

/**
 * 站内通知平台服务实现。
 *
 * <p>隔离模型：所有面向用户的查询/更新/删除都显式带 {@code recipient_id = 当前登录账户ID}
 * （即使 admin / dataScope=ALL 也不能跨账户读写）；同时 {@code sys_notification} 已注册
 * owner-scope 供方言对非超管兜底。只有发布落库的幂等写入在 {@link SystemContext#runAsInternal}
 * 内执行，且每次写入的 recipient_id 来自发布命令的接收人集合。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_CATEGORY_LENGTH = 32;
    private static final String CONFLICT_MESSAGE = "通知已被并发修改，请刷新后重试";
    private static final String NOT_FOUND_MESSAGE = "通知不存在或不可见";

    private final SysNotificationMapper notificationMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(NotificationPublishCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "发布参数不能为空");
        }
        String resolvedEventKey = command.eventKey() != null
                ? command.eventKey() : UUID.randomUUID().toString();
        eventPublisher.publishEvent(new NotificationPublishEvent(command, resolvedEventKey, MDC.get("traceId")));
    }

    /**
     * 事务提交后由监听器调用的实际落库逻辑（异步线程执行）。
     * 单接收人失败只记 warn 并继续其余接收人；唯一键冲突视为幂等命中静默忽略。
     */
    public int deliverAfterCommit(NotificationPublishEvent event) {
        NotificationPublishCommand command = event.command();
        String eventKey = event.resolvedEventKey();
        String payloadJson = serializePayload(command.payload(), event.resolvedEventKey());
        int delivered = 0;
        for (UUID recipientId : command.recipients()) {
            final int[] inserted = new int[1];
            try {
                SystemContext.runAsInternal(() -> inserted[0] =
                        insertOneIfAbsent(command, recipientId, eventKey, payloadJson));
                delivered += inserted[0];
            } catch (Exception e) {
                log.warn("[通知] 投递失败（不影响主业务）: recipientId={}, eventKey={}", recipientId, eventKey, e);
            }
        }
        return delivered;
    }

    private int insertOneIfAbsent(NotificationPublishCommand command, UUID recipientId,
                                  String eventKey, String payloadJson) {
        QueryWrapper existsQuery = QueryWrapper.create()
                .where(SYS_NOTIFICATION.RECIPIENT_ID.eq(recipientId))
                .and(SYS_NOTIFICATION.EVENT_KEY.eq(eventKey))
                .and(SYS_NOTIFICATION.DELETED.eq(0));
        Long exists = notificationMapper.selectCountByQuery(existsQuery);
        if (exists != null && exists > 0) {
            return 0;
        }
        SysNotification entity = new SysNotification()
                .setId(UuidV7Generator.next())
                .setRecipientId(recipientId)
                .setChannel(command.channel())
                .setCategory(command.category())
                .setEventType(command.eventType())
                .setTitle(command.title())
                .setContent(command.content() != null ? command.content() : "")
                .setTargetType(command.targetType())
                .setTargetId(command.targetId())
                .setTargetUrl(command.targetUrl())
                .setActorId(command.actorId())
                .setPayloadJson(payloadJson)
                .setEventKey(eventKey)
                .setReadStatus(0);
        entity.setVersion(0L);
        entity.setDeleted(0);
        entity.setDeleteTime(0L);
        entity.setCreatedBy(command.actorId() != null ? command.actorId() : recipientId);
        try {
            return notificationMapper.insert(entity);
        } catch (DuplicateKeyException duplicate) {
            log.debug("[通知] 命中幂等唯一键（并发重复投递忽略）: recipientId={}, eventKey={}", recipientId, eventKey);
            return 0;
        }
    }

    private String serializePayload(java.util.Map<String, Object> payload, String eventKey) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        try {
            return tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalArgumentException("payload 无法序列化为 JSON: eventKey=" + eventKey, e);
        }
    }

    @Override
    public Page<NotificationVO> pageMyNotifications(NotificationQueryDto queryDto) {
        NotificationQueryDto query = queryDto != null ? queryDto : new NotificationQueryDto(null, null, null, null);
        validateCategory(query.category());
        UUID accountId = requireCurrentAccountId();
        Page<SysNotification> page = PageUtils.of(query.pageNum(), query.pageSize());
        if (query.pageSize() == null || query.pageSize() < 1) {
            page = new Page<>(page.getPageNumber(), DEFAULT_PAGE_SIZE);
        }
        QueryWrapper wrapper = baseOwnerQuery(accountId)
                .orderBy(SYS_NOTIFICATION.CREATED.desc())
                .orderBy(SYS_NOTIFICATION.ID.desc());
        if (query.category() != null && !query.category().isBlank()) {
            wrapper.and(SYS_NOTIFICATION.CATEGORY.eq(query.category().trim()));
        }
        if (query.readStatus() != null) {
            wrapper.and(SYS_NOTIFICATION.READ_STATUS.eq(query.readStatus()));
        }
        Page<SysNotification> result = notificationMapper.paginate(page, wrapper);
        Page<NotificationVO> voPage = new Page<>(result.getPageNumber(), result.getPageSize(), result.getTotalRow());
        voPage.setRecords(result.getRecords().stream().map(this::toVo).toList());
        return voPage;
    }

    @Override
    public long unreadCount(String category) {
        validateCategory(category);
        UUID accountId = requireCurrentAccountId();
        QueryWrapper wrapper = baseOwnerQuery(accountId)
                .and(SYS_NOTIFICATION.READ_STATUS.eq(0));
        if (category != null && !category.isBlank()) {
            wrapper.and(SYS_NOTIFICATION.CATEGORY.eq(category.trim()));
        }
        Long count = notificationMapper.selectCountByQuery(wrapper);
        return count != null ? count : 0L;
    }

    @Override
    public void markRead(UUID id, Long version) {
        if (id == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "通知ID不能为空");
        }
        requireVersion(version);
        UUID accountId = requireCurrentAccountId();
        UpdateWrapper<SysNotification> update = UpdateWrapper.of(SysNotification.class)
                .set(SYS_NOTIFICATION.READ_STATUS, 1)
                .set(SYS_NOTIFICATION.READ_AT, LocalDateTime.now())
                .setRaw(SYS_NOTIFICATION.VERSION, SYS_NOTIFICATION.VERSION.add(1));
        int affected = notificationMapper.updateByQuery(update.toEntity(),
                QueryWrapper.create()
                        .where(SYS_NOTIFICATION.ID.eq(id))
                        .and(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                        .and(SYS_NOTIFICATION.VERSION.eq(version))
                        .and(SYS_NOTIFICATION.DELETED.eq(0)));
        if (affected == 0) {
            ensureOwnedAndThrowConflict(id, accountId);
        }
    }

    @Override
    public long markAllRead(String category) {
        validateCategory(category);
        UUID accountId = requireCurrentAccountId();
        UpdateWrapper<SysNotification> update = UpdateWrapper.of(SysNotification.class)
                .set(SYS_NOTIFICATION.READ_STATUS, 1)
                .set(SYS_NOTIFICATION.READ_AT, LocalDateTime.now())
                .setRaw(SYS_NOTIFICATION.VERSION, SYS_NOTIFICATION.VERSION.add(1));
        QueryWrapper wrapper = QueryWrapper.create()
                .where(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                .and(SYS_NOTIFICATION.READ_STATUS.eq(0))
                .and(SYS_NOTIFICATION.DELETED.eq(0));
        if (category != null && !category.isBlank()) {
            wrapper.and(SYS_NOTIFICATION.CATEGORY.eq(category.trim()));
        }
        return notificationMapper.updateByQuery(update.toEntity(), wrapper);
    }

    @Override
    public void deleteMyNotification(UUID id, Long version) {
        if (id == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "通知ID不能为空");
        }
        requireVersion(version);
        UUID accountId = requireCurrentAccountId();
        int affected = notificationMapper.deleteByQuery(QueryWrapper.create()
                .where(SYS_NOTIFICATION.ID.eq(id))
                .and(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                .and(SYS_NOTIFICATION.VERSION.eq(version))
                .and(SYS_NOTIFICATION.DELETED.eq(0)));
        if (affected == 0) {
            ensureOwnedAndThrowConflict(id, accountId);
        }
    }

    private void ensureOwnedAndThrowConflict(UUID id, UUID accountId) {
        Long owned = notificationMapper.selectCountByQuery(
                QueryWrapper.create()
                        .where(SYS_NOTIFICATION.ID.eq(id))
                        .and(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                        .and(SYS_NOTIFICATION.DELETED.eq(0)));
        if (owned == null || owned == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, NOT_FOUND_MESSAGE);
        }
        throw new BusinessException(ErrorCode.CONFLICT, CONFLICT_MESSAGE);
    }

    private static void requireVersion(Long version) {
        if (version == null || version < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "版本号不能为空且必须为非负整数");
        }
    }

    private static void validateCategory(String category) {
        if (category != null && category.length() > MAX_CATEGORY_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "业务分类长度不能超过 " + MAX_CATEGORY_LENGTH);
        }
    }

    private QueryWrapper baseOwnerQuery(UUID accountId) {
        return QueryWrapper.create().where(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId));
    }

    private UUID requireCurrentAccountId() {
        com.ruanzh.context.LoginAccountContext.Snapshot snapshot = com.ruanzh.context.LoginAccountContext.get();
        UUID accountId = snapshot != null
                ? (snapshot.loggedIn() && snapshot.loginAccount() != null
                        ? snapshot.loginAccount().getId() : null)
                : com.ruanzh.util.SaTokenUtils.getLoginIdAsUuid();
        if (accountId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户未登录");
        }
        return accountId;
    }

    private NotificationVO toVo(SysNotification entity) {
        return new NotificationVO(entity.getId(), entity.getChannel(), entity.getCategory(),
                entity.getEventType(), entity.getTitle(), entity.getContent(), entity.getTargetType(),
                entity.getTargetId(), entity.getTargetUrl(), entity.getActorId(), entity.getPayloadJson(),
                entity.getReadStatus(), entity.getReadAt(), entity.getVersion(), entity.getCreated());
    }
}
