package com.ruanzh;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.ruanzh.message.entity.table.SysNotificationTableDef.SYS_NOTIFICATION;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PM 任务通知真库集成冒烟（隔离临时 MySQL/Redis，默认门禁跳过）。
 *
 * <p>由 {@code scripts/verify-pm-notification-mysql.sh} 驱动，真实执行 PM 创建（带执行人）、评论、
 * 状态变更、普通编辑、转派与评论+状态写操作，核对 {@code sys_notification} 异步落库：接收人=执行人+报告人、
 * 去重、排除操作人、事件类型/幂等键/站内路径正确、主业务 409 冲突不新增通知。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@EnabledIfSystemProperty(named = "pm.noti.smoke.mysql", matches = "true")
@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = MainApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:13307/ruan_pm_noti_verify?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true",
        "spring.datasource.username=root",
        "spring.datasource.password=${PM_NOTI_SMOKE_DB_PASSWORD}",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=16381",
        "spring.data.redis.password=${PM_NOTI_SMOKE_REDIS_PASSWORD}",
        "spring.quartz.auto-startup=false",
        "app.email.mock-enabled=true"
})
@ActiveProfiles("dev")
class PmNotificationMysqlSmokeTest {

    private static final long DELIVERY_TIMEOUT_MS = 10_000L;

    @Autowired
    private PmProjectBizService pmProjectBizService;
    @Autowired
    private PmTaskBizService pmTaskBizService;
    @Autowired
    private PmTaskActivityBizService pmTaskActivityBizService;
    @Autowired
    private PmProjectMemberService pmProjectMemberService;
    @Autowired
    private SysRoleMapper sysRoleMapper;
    @Autowired
    private SysNotificationMapper notificationMapper;

    private final UUID ownerAccount = UUID.randomUUID();
    private final UUID assigneeAccount = UUID.randomUUID();
    private final UUID adminAccount = UUID.randomUUID();

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    @Test
    void realPmWritesDeliverExpectedNotificationsWithoutDuplicates() throws Exception {
        as(ownerAccount);
        UUID projectId = createProject();
        addMember(projectId, assigneeAccount, PmPermissionCodes.ROLE_PROJECT_MEMBER);
        addMember(projectId, adminAccount, PmPermissionCodes.ROLE_PROJECT_ADMIN);

        // 1) 创建任务带执行人：接收人=新执行人+报告人(old owner)排除操作人(owner) → 仅 assignee
        PmTaskVO task = pmTaskBizService.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK,
                "通知冒烟任务", null, null, 3, assigneeAccount, null, null, null, null));
        UUID taskId = task.id();
        awaitNotifications(taskId, 1);
        assertEventRows(taskId, "pm.task.assigned", Map.of(assigneeAccount, 1), ownerAccount);

        // 2) 报告人(owner)评论：排除评论人 → 仅 assignee
        pmTaskActivityBizService.comment(taskId, new PmTaskCommentCreateDto("owner 评论", null, null, null));
        awaitNotifications(taskId, 2);

        // 3) 执行人(assignee)评论：排除评论人 → 仅 owner
        as(assigneeAccount);
        pmTaskActivityBizService.comment(taskId, new PmTaskCommentCreateDto("assignee 评论", null, null, null));
        awaitNotifications(taskId, 3);

        // 4) 无关管理员(admin)评论：接收人=执行人+报告人（均不排除，且 admin 自己被排除）
        as(adminAccount);
        pmTaskActivityBizService.comment(taskId, new PmTaskCommentCreateDto("admin 评论", null, null, null));
        awaitNotifications(taskId, 5);

        // 5) 报告人(owner)改状态 backlog→todo：仅 assignee
        as(ownerAccount);
        pmTaskBizService.changeStatus(taskId, new PmTaskStatusUpdateDto(PmStatus.TODO, 0L, null, null, null));
        awaitNotifications(taskId, 6);

        // 6) 报告人(owner)普通编辑优先级：仅 assignee
        pmTaskBizService.update(taskId, new PmTaskUpdateDto(1L, "通知冒烟任务", null, PmStatus.TYPE_TASK,
                2, PmStatus.TODO, assigneeAccount, null, null, null));
        awaitNotifications(taskId, 7);

        // 7) 管理员(admin)转派给 admin 自己：新执行人=操作人排除 → 仅报告人(owner)
        as(adminAccount);
        pmTaskBizService.update(taskId, new PmTaskUpdateDto(2L, "通知冒烟任务", null, PmStatus.TYPE_TASK,
                2, PmStatus.TODO, adminAccount, null, null, null));
        awaitNotifications(taskId, 8);

        // 8) 报告人(owner)评论+状态 todo→done：新执行人 admin + 报告人 owner − 操作人 owner → 仅 admin；
        //    评论与状态变更各发一条独立事件（eventKey 含各自 activity id）
        as(ownerAccount);
        pmTaskBizService.commentWithStatus(taskId, new PmTaskCommentWithStatusDto("验收通过", null, null,
                PmStatus.DONE, null, 3L, null, null));
        awaitNotifications(taskId, 10);

        List<SysNotification> rows = notifications(taskId);
        assertEquals(10, rows.size(), "事件总数应为 10 条（无重复、无多字段双发）");
        assertNoDuplicateRecipientEventKey(rows);
        rows.forEach(row -> {
            assertEquals("pm", row.getCategory());
            assertEquals("task", row.getTargetType());
            assertEquals(taskId, row.getTargetId());
            assertEquals("/pm/task/" + taskId, row.getTargetUrl());
            assertEquals("in_app", row.getChannel());
            assertEquals(0, row.getReadStatus());
            assertTrue(row.getEventKey().startsWith(row.getEventType() + ":"));
            assertNotNull(row.getPayloadJson());
            assertTrue(row.getPayloadJson().contains("taskKey") && row.getPayloadJson().contains("projectKey"));
            assertFalse(row.getContent().contains("secret"));
        });
        assertEventRows(taskId, "pm.task.assigned", Map.of(
                assigneeAccount, 1,
                ownerAccount, 1), null);
        assertEventRows(taskId, "pm.task.commented", Map.of(
                assigneeAccount, 2,
                ownerAccount, 2,
                adminAccount, 1), null);
        assertEventRows(taskId, "pm.task.status_changed", Map.of(
                assigneeAccount, 1,
                adminAccount, 1), null);
        assertEventRows(taskId, "pm.task.edited", Map.of(assigneeAccount, 1), null);

        // 9) 旧 version 改状态 → 409 主业务失败，不新增通知
        BusinessException conflict = assertThrows(BusinessException.class, () -> pmTaskBizService.changeStatus(
                taskId, new PmTaskStatusUpdateDto(PmStatus.BACKLOG, 3L, null, null, null)));
        assertEquals(409, conflict.getCode());
        Thread.sleep(300);
        assertEquals(10, notifications(taskId).size(), "主业务失败不得新增通知");

        // 10) 执行人=报告人：创建不给自己发；admin 评论只给去重后的 owner 发 1 条
        as(ownerAccount);
        PmTaskVO selfTask = pmTaskBizService.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK,
                "执行人即报告人", null, null, 3, ownerAccount, null, null, null, null));
        UUID selfTaskId = selfTask.id();
        as(adminAccount);
        pmTaskActivityBizService.comment(selfTaskId, new PmTaskCommentCreateDto("管理员评论", null, null, null));
        awaitNotifications(selfTaskId, 1);
        Thread.sleep(300);
        List<SysNotification> selfRows = notifications(selfTaskId);
        assertEquals(1, selfRows.size(), "创建者=执行人=报告人不给自己发；评论按去重后 owner 单条投递");
        assertEquals("pm.task.commented", selfRows.get(0).getEventType());
        assertEquals(ownerAccount, selfRows.get(0).getRecipientId());
        assertEquals(adminAccount, selfRows.get(0).getActorId());
    }

    private UUID createProject() {
        String key = ("PN" + UUID.randomUUID().toString().replace("-", "")).substring(0, 12).toUpperCase();
        PmProjectVO project = pmProjectBizService.create(new PmProjectCreateDto(key, "通知冒烟项目",
                null, null, null));
        return project.id();
    }

    private void addMember(UUID projectId, UUID accountId, String roleCode) {
        SysRole role = sysRoleMapper.selectOneByQuery(QueryWrapper.create()
                .where(SYS_ROLE.ROLE_CODE.eq(roleCode))
                .and(SYS_ROLE.SCOPE.eq("project")));
        assertNotNull(role, "V28 种子项目角色缺失: " + roleCode);
        PmProjectMember member = new PmProjectMember();
        member.setProjectId(projectId);
        member.setAccountId(accountId);
        member.setRoleId(role.getId());
        member.setJoinedAt(LocalDateTime.now());
        pmProjectMemberService.save(member);
    }

    private static LoginAccount account(UUID id) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        return account;
    }

    private static void as(UUID accountId) {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account(accountId)));
    }

    private List<SysNotification> notifications(UUID taskId) {
        return SystemContext.callAsInternal(() -> notificationMapper.selectListByQuery(QueryWrapper.create()
                .where(SYS_NOTIFICATION.TARGET_ID.eq(taskId))));
    }

    private void awaitNotifications(UUID taskId, int expected) throws Exception {
        long deadline = System.currentTimeMillis() + DELIVERY_TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            if (notifications(taskId).size() >= expected) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("等待通知落库超时: taskId=" + taskId + ", expected=" + expected
                + ", actual=" + notifications(taskId).size());
    }

    private void assertEventRows(UUID taskId, String eventType, Map<UUID, Integer> expectedRecipientCounts,
                                 UUID expectedActor) {
        List<SysNotification> rows = notifications(taskId).stream()
                .filter(row -> eventType.equals(row.getEventType()))
                .toList();
        Map<UUID, Long> actualCounts = rows.stream()
                .collect(Collectors.groupingBy(SysNotification::getRecipientId, Collectors.counting()));
        Map<UUID, Long> expected = expectedRecipientCounts.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().longValue()));
        assertEquals(expected, actualCounts, eventType + " 接收人/条数不符: " + actualCounts);
        if (expectedActor != null) {
            rows.forEach(row -> assertEquals(expectedActor, row.getActorId()));
        }
        rows.stream()
                .sorted(Comparator.comparing(SysNotification::getEventKey))
                .forEach(row -> assertEquals("/pm/task/" + taskId, row.getTargetUrl()));
    }

    private static void assertNoDuplicateRecipientEventKey(List<SysNotification> rows) {
        long distinct = rows.stream()
                .map(row -> row.getRecipientId() + "|" + row.getEventKey())
                .distinct()
                .count();
        assertEquals(rows.size(), distinct, "同一接收人同一 eventKey 不得重复投递");
    }
}
