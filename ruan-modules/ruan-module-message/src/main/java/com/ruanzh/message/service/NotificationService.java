package com.ruanzh.message.service;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.vo.NotificationVO;

/**
 * 站内通知平台服务：调用方统一通过 {@link #publish(NotificationPublishCommand)} 投递通知，
 * 业务模块不直接写 {@code sys_notification} 表。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface NotificationService {

    /**
     * 发布站内通知：发布领域事件，由监听器在业务事务 AFTER_COMMIT 后异步落库。
     * 非事务上下文调用时按 AFTER_COMMIT 监听器 fallback 语义投递。
     *
     * @param command 发布命令（非空）
     */
    void publish(NotificationPublishCommand command);

    /**
     * 分页查询当前登录账户的通知（强制 recipient_id = 当前账户）。
     *
     * @param queryDto 查询条件（pageNum/pageSize/category/readStatus）
     * @return 当前账户通知分页
     */
    Page<NotificationVO> pageMyNotifications(NotificationQueryDto queryDto);

    /**
     * 统计当前登录账户的未读数（可选按 category 过滤）。
     *
     * @param category 业务分类（可空）
     * @return 未读条数
     */
    long unreadCount(String category);

    /**
     * 单条标记已读（仅本人，乐观锁）。
     *
     * @param id      通知 ID
     * @param version 期望版本号
     */
    void markRead(java.util.UUID id, Long version);

    /**
     * 当前账户全部（或指定分类）未读通知标记已读。
     *
     * @param category 业务分类（可空）
     * @return 更新行数
     */
    long markAllRead(String category);

    /**
     * 逻辑删除当前账户的单条通知（乐观锁）。
     *
     * @param id      通知 ID
     * @param version 期望版本号
     */
    void deleteMyNotification(java.util.UUID id, Long version);
}
