package com.ruanzh;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStandardItemDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.pm.entity.table.PmPlanTableDef.PM_PLAN;
import static com.ruanzh.pm.entity.table.PmBadCaseTableDef.PM_BAD_CASE;
import static com.ruanzh.pm.entity.table.PmTaskStateTableDef.PM_TASK_STATE;
import static com.ruanzh.pm.entity.table.PmTaskActivityTableDef.PM_TASK_ACTIVITY;
import static com.ruanzh.pm.entity.table.PmTaskStandardTableDef.PM_TASK_STANDARD;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 阶段 3 真库/真事务并发 409 行为级冒烟（阮老师 2c 非阻断提醒：现有并发 409 以 mock 事务链为主）。
 *
 * <p>仅在显式指定 {@code -Dpm.smoke.mysql=true} 且本机有临时 MySQL(3307)+Redis(6380) 容器时运行
 * （由 {@code scripts/verify-pm-concurrency-mysql.sh} 起容器、建库并调用；默认 {@code mvn clean test}
 * 因 {@link EnabledIfSystemProperty} 被跳过，不影响常规门禁）。</p>
 *
 * <p>真 Spring Boot 上下文（Flyway V1→V28 在空库上真实执行、真实 MyBatis-Flex + 真实事务管理器 +
 * 真实 Redis 缓存/@Idempotent 基础设施），覆盖四项：</p>
 * <ol>
 *   <li>两线程同 version 并发改同一任务 → 仅一方成功、另一方 409「数据已被其他用户修改，请刷新后重试」；</li>
 *   <li>comments-with-status 两实体（pm_task + pm_task_standard）同事务：并发仅一方成功、另一方 409；
 *       且两实体任一 0 行时整体回滚（无半写入：任务成功更新后标准 0 行 → 任务也不落库、无活动残留）；</li>
 *   <li>创建任务重试 @Idempotent 拦截 → num 不跳号（PmTaskController 代理 + 真 Redis SETNX）；</li>
 *   <li>owner 转让并发（FOR UPDATE 锁 pm_project 行）→ 仅一次成功（2b 回归）。</li>
 * </ol>
 *
 * @author ruanzh
 * @since 1.0
 */
@EnabledIfSystemProperty(named = "pm.smoke.mysql", matches = "true")
@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = MainApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:3307/ruan_verify_pm?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true",
        "spring.datasource.username=root",
        "spring.datasource.password=verify_root_pwd",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=6380",
        "spring.data.redis.password=verify_redis",
        "spring.quartz.auto-startup=false"
})
@ActiveProfiles("dev")
class PmConcurrencyMysqlSmokeTest {

    private static final String CONFLICT_MESSAGE = "数据已被其他用户修改，请刷新后重试";

    @Autowired
    private PmProjectBizService pmProjectBizService;
    @Autowired
    private PmTaskBizService pmTaskBizService;
    @Autowired
    private PmProjectMemberBizService pmProjectMemberBizService;
    @Autowired
    private PmProjectMemberService pmProjectMemberService;
    @Autowired
    private PmTaskController pmTaskController;
    @Autowired
    private PmProjectMapper pmProjectMapper;
    @Autowired
    private PmTaskMapper pmTaskMapper;
    @Autowired
    private PmTaskStandardMapper pmTaskStandardMapper;
    @Autowired
    private PmTaskActivityMapper pmTaskActivityMapper;
    @Autowired
    private SysRoleMapper sysRoleMapper;
    @Autowired
    private com.ruanzh.pm.dao.PmProjectMemberMapper pmProjectMemberMapper;
    @Autowired
    private com.ruanzh.pm.dao.PmPlanMapper pmPlanMapper;
    @Autowired
    private com.ruanzh.pm.dao.PmTaskStateMapper pmTaskStateMapper;
    @Autowired
    private com.ruanzh.pm.dao.PmBadCaseMapper pmBadCaseMapper;
    @Autowired
    private com.ruanzh.pm.service.biz.PmPlanBizService pmPlanBizService;
    @Autowired
    private com.ruanzh.pm.service.biz.PmTaskStateBizService pmTaskStateBizService;
    @Autowired
    private com.ruanzh.pm.service.biz.PmBadCaseBizService pmBadCaseBizService;
    @Autowired
    private org.springframework.transaction.PlatformTransactionManager txManager;

    private final UUID ownerAccount = UUID.randomUUID();
    private final UUID secondAccount = UUID.randomUUID();

    private UUID ownerRoleId;
    private UUID adminRoleId;

    @BeforeEach
    void bindOwner() {
        as(ownerAccount);
        ownerRoleId = roleIdByCode(PmPermissionCodes.ROLE_PROJECT_OWNER);
        adminRoleId = roleIdByCode(PmPermissionCodes.ROLE_PROJECT_ADMIN);
    }

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    private static LoginAccount account(UUID id) {
        LoginAccount a = new LoginAccount();
        a.setId(id);
        return a;
    }

    private static void as(UUID accountId) {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account(accountId)));
    }

    private String uniqueKey(String prefix) {
        return (prefix + UUID.randomUUID().toString().replace("-", "")).substring(0, 14).toUpperCase();
    }

    /** 建项目（owner=ownerAccount；11 个生效状态模板复制）+ 返回项目 ID。 */
    private UUID createProject() {
        PmProjectVO p = pmProjectBizService.create(new PmProjectCreateDto(uniqueKey("SMK"), "冒烟项目",
                null, null, null));
        return p.id();
    }

    private UUID roleIdByCode(String roleCode) {
        SysRole role = sysRoleMapper.selectOneByQuery(QueryWrapper.create()
                .where(SYS_ROLE.ROLE_CODE.eq(roleCode))
                .and(SYS_ROLE.SCOPE.eq("project")));
        assertNotNull(role, "V28 种子项目角色缺失: " + roleCode);
        return role.getId();
    }

    /** 把 secondAccount 加为 project_member（走真实 PmProjectMemberService）。 */
    private void addSecondMember(UUID projectId) {
        PmProjectMember member = new PmProjectMember();
        member.setProjectId(projectId);
        member.setAccountId(secondAccount);
        member.setRoleId(roleIdByCode(PmPermissionCodes.ROLE_PROJECT_MEMBER));
        member.setJoinedAt(LocalDateTime.now());
        pmProjectMemberService.save(member);
    }

    private PmTaskVO createTask(UUID projectId, String title) {
        return pmTaskBizService.create(new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, title, null, null,
                null, null, null, null, null,
                List.of(new PmTaskStandardItemDto("验收标准-" + title, null))));
    }

    private static void report(String scenario, List<Object> results) {
        System.out.println("[SMOKE] " + scenario + " -> " + describe(results));
    }

    private static String describe(List<Object> results) {
        StringBuilder sb = new StringBuilder("[");
        for (Object o : results) {
            if (o instanceof Throwable t) {
                sb.append("EX:").append(t.getClass().getSimpleName()).append(":").append(t.getMessage());
            } else {
                sb.append("OK:").append(o == null ? "null" : o.getClass().getSimpleName());
            }
            sb.append(" | ");
        }
        return sb.append("]").toString();
    }

    private PmTask dbTask(UUID id) {
        return pmTaskMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK.ID.eq(id)));
    }

    private PmTaskStandard dbStandard(UUID taskId) {
        return pmTaskStandardMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK_STANDARD.TASK_ID.eq(taskId)));
    }

    private long activityCount(UUID taskId) {
        return pmTaskActivityMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_ACTIVITY.TASK_ID.eq(taskId))).size();
    }

    /**
     * 两线程同 barrier 并发执行（每个线程绑定自己的 LoginAccountContext 快照——ThreadLocal 不跨线程继承），
     * 返回两个结果（成功值或抛出的异常）。
     */
    private List<Object> runConcurrent(UUID accountId, Callable<Object> a, Callable<Object> b) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Object> wrappedA = () -> {
                as(accountId);
                try {
                    barrier.await(10, TimeUnit.SECONDS);
                    return a.call();
                } catch (RuntimeException e) {
                    return e;
                } finally {
                    LoginAccountContext.clear();
                }
            };
            Callable<Object> wrappedB = () -> {
                as(accountId);
                try {
                    barrier.await(10, TimeUnit.SECONDS);
                    return b.call();
                } catch (RuntimeException e) {
                    return e;
                } finally {
                    LoginAccountContext.clear();
                }
            };
            Future<Object> fa = pool.submit(wrappedA);
            Future<Object> fb = pool.submit(wrappedB);
            return List.of(fa.get(30, TimeUnit.SECONDS), fb.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    // ==================== ① 两线程同 version 并发改同一任务 ====================

    @Test
    void concurrentUpdate_sameVersion_onlyOneSucceeds_other409() throws Exception {
        UUID projectId = createProject();
        PmTaskVO task = createTask(projectId, "并发更新任务");
        UUID taskId = task.id();

        Callable<Object> ra = () -> pmTaskBizService.update(taskId, new PmTaskUpdateDto(0L, "并发A", null,
                PmStatus.TYPE_TASK, null, null, null, null, null, null));
        Callable<Object> rb = () -> pmTaskBizService.update(taskId, new PmTaskUpdateDto(0L, "并发B", null,
                PmStatus.TYPE_TASK, null, null, null, null, null, null));

        List<Object> results = runConcurrent(ownerAccount, ra, rb);
        report("concurrentUpdate_sameVersion", results);

        List<PmTaskVO> success = results.stream().filter(PmTaskVO.class::isInstance).map(o -> (PmTaskVO) o).toList();
        List<BusinessException> failures = results.stream().filter(BusinessException.class::isInstance)
                .map(o -> (BusinessException) o).toList();
        assertEquals(1, success.size(), "并发改同一任务只能一方成功, results=" + describe(results));
        assertEquals(1, failures.size(), "另一方必须失败, results=" + describe(results));
        assertEquals(409, failures.get(0).getCode(), "失败方必须 409 乐观锁冲突: " + failures.get(0).getMessage());
        assertEquals(CONFLICT_MESSAGE, failures.get(0).getMessage());

        // 真实 DB：只落成功方的改动、version 只 +1（无第二次覆盖写）
        PmTask persisted = dbTask(taskId);
        assertEquals(success.get(0).title(), persisted.getTitle());
        assertEquals(1L, persisted.getVersion(), "version 只递增一次");
    }

    // ==================== ② comments-with-status 两实体同事务（并发 + 回滚） ====================

    @Test
    void concurrentCommentWithStatus_twoEntitiesInOneTx_onlyOneSucceeds_other409() throws Exception {
        UUID projectId = createProject();
        PmTaskVO task = createTask(projectId, "并发验收任务");
        UUID taskId = task.id();
        UUID standardId = dbStandard(taskId).getId();

        Callable<Object> ra = () -> pmTaskBizService.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(
                "并发验收A", null, null, PmStatus.DONE,
                List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), 0L, null, null));
        Callable<Object> rb = () -> pmTaskBizService.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(
                "并发验收B", null, null, PmStatus.DONE,
                List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), 0L, null, null));

        List<Object> results = runConcurrent(ownerAccount, ra, rb);
        report("concurrentCommentWithStatus_twoEntities", results);

        List<PmTaskDetailVO> success = results.stream().filter(PmTaskDetailVO.class::isInstance)
                .map(o -> (PmTaskDetailVO) o).toList();
        List<BusinessException> failures = results.stream().filter(BusinessException.class::isInstance)
                .map(o -> (BusinessException) o).toList();
        assertEquals(1, success.size(), "并发验收（两实体同事务）只能一方成功, results=" + describe(results));
        assertEquals(1, failures.size(), "另一方必须失败, results=" + describe(results));
        assertEquals(409, failures.get(0).getCode(), "失败方 409: " + failures.get(0).getMessage());

        // 真实 DB 一致性：任务 done/version=1、标准 passed/version=1、仅一方的评论活动落库（无半写入/双写）
        PmTask t = dbTask(taskId);
        assertEquals(PmStatus.DONE, t.getStatus());
        assertEquals(1L, t.getVersion(), "任务 version 只 +1");
        PmTaskStandard s = dbStandard(taskId);
        assertEquals(PmStatus.PASSED, s.getStatus());
        assertEquals(1L, s.getVersion(), "标准 version 只 +1");
        List<PmTaskActivity> activities = pmTaskActivityMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK_ACTIVITY.TASK_ID.eq(taskId)));
        long commentCount = activities.stream().filter(a -> PmStatus.OP_COMMENT.equals(a.getOperation())).count();
        assertEquals(1, commentCount, "仅成功方的评论活动落库（失败方整体回滚，无半写入）");
        assertEquals(PmStatus.DONE, success.get(0).task().status());
        long editCount = activities.stream().filter(a -> PmStatus.OP_EDIT.equals(a.getOperation())).count();
        assertEquals(2, editCount, "状态变更 edit + 标准勾选 edit 各 1 条（仅成功方）");
    }

    @Test
    void commentWithStatus_standard0Rows_rollsBackTaskUpdateWholeTx() throws Exception {
        UUID projectId = createProject();
        PmTaskVO task = createTask(projectId, "整体回滚任务");
        UUID taskId = task.id();
        UUID standardId = dbStandard(taskId).getId();
        long beforeActivities = activityCount(taskId);

        // 顶层 version 正确（任务条件更新会成功）、标准 version 错误（999 → 0 行）→ 同事务整体回滚
        BusinessException ex = null;
        try {
            pmTaskBizService.commentWithStatus(taskId, new PmTaskCommentWithStatusDto(
                    "不应落库的评论", null, null, PmStatus.DONE,
                    List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 999L)), 0L, null, null));
        } catch (BusinessException e) {
            ex = e;
        }
        assertNotNull(ex, "标准 0 行必须抛异常");
        assertEquals(409, ex.getCode());
        assertEquals(CONFLICT_MESSAGE, ex.getMessage());

        // 整体回滚：任务 status/version 未变（半写入被撤销）、标准未变、无活动/评论残留
        PmTask t = dbTask(taskId);
        assertEquals(PmStatus.BACKLOG, t.getStatus(), "任务更新必须随事务整体回滚");
        assertEquals(0L, t.getVersion(), "任务 version 不得递增");
        PmTaskStandard s = dbStandard(taskId);
        assertEquals(PmStatus.PENDING, s.getStatus());
        assertEquals(0L, s.getVersion());
        assertEquals(beforeActivities, activityCount(taskId), "失败事务不得留下活动（无评论/编辑残留）");
    }

    // ==================== ③ 创建任务重试 @Idempotent 拦截，num 不跳号 ====================

    @Test
    void createTaskRetry_blockedByIdempotent_numNotSkipped() {
        UUID projectId = createProject();
        int seqBefore;
        PmProject before = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        seqBefore = before.getNumSeq();

        PmTaskCreateDto dto = new PmTaskCreateDto(projectId, PmStatus.TYPE_TASK, "幂等重试任务", null, null,
                null, null, null, null, null, null);
        Result<PmTaskVO> first = pmTaskController.create(dto);
        assertEquals(200, first.getCode());
        Integer numFirst = first.getData().num();

        // 10s 内同请求重试：@Idempotent 拦截（Redis SETNX 命中已存在 key）
        BusinessException repeat = null;
        try {
            pmTaskController.create(dto);
        } catch (BusinessException e) {
            repeat = e;
        }
        System.out.println("[SMOKE] createTaskRetry first.num=" + numFirst + " second=" + (repeat == null ? "null"
                : repeat.getCode() + ":" + repeat.getMessage()));
        assertNotNull(repeat, "同请求重试必须被 @Idempotent 拦截");
        assertEquals(4009, repeat.getCode(), "重复请求码（ErrorCode.REPEAT_REQUEST）");

        // num 不跳号：num_seq 只 +1；任务只 1 条（重试未进入分配器）
        PmProject after = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        assertEquals(seqBefore + 1, after.getNumSeq(), "num_seq 只涨 1（重试未调用分配器，不跳号）");
        assertEquals(seqBefore + 1, numFirst, "首次创建拿到的 num = num_seq 新值");
        List<PmTask> sameTitle = pmTaskMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_TASK.PROJECT_ID.eq(projectId)).and(PM_TASK.TITLE.eq("幂等重试任务")));
        assertEquals(1, sameTitle.size(), "重试被拦截，只落一条任务");
    }

    // ==================== ④ owner 转让并发仅一次成功（FOR UPDATE 回归） ====================

    @Test
    void concurrentTransferOwner_onlyOneSucceeds() throws Exception {
        UUID projectId = createProject();
        addSecondMember(projectId);
        PmProject project = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        long version = project.getVersion();

        Callable<Object> ra = () -> pmProjectMemberBizService.transferOwner(projectId,
                new PmProjectOwnerTransferDto(version, secondAccount));
        Callable<Object> rb = () -> pmProjectMemberBizService.transferOwner(projectId,
                new PmProjectOwnerTransferDto(version, secondAccount));

        List<Object> results = runConcurrent(ownerAccount, ra, rb);
        report("concurrentTransferOwner", results);

        List<PmProjectVO> success = results.stream().filter(PmProjectVO.class::isInstance)
                .map(o -> (PmProjectVO) o).toList();
        List<BusinessException> failures = results.stream().filter(BusinessException.class::isInstance)
                .map(o -> (BusinessException) o).toList();
        assertEquals(1, success.size(), "owner 转让并发只能一次成功, results=" + describe(results));
        assertEquals(1, failures.size(), "另一方必须失败, results=" + describe(results));
        int code = failures.get(0).getCode();
        assertTrue(code == 409 || code == 403,
                "失败方应为 409（FOR UPDATE 后 version 不符）或 403（提交后再判 owner），实际 " + code
                        + ": " + failures.get(0).getMessage());
        if (code == 409) {
            assertEquals(CONFLICT_MESSAGE, failures.get(0).getMessage());
        }

        // 真实 DB：owner 唯一（恰好 1 条 project_owner）、旧 owner→admin、project.version 递增
        Long ownerCount = pmProjectMemberMapper.selectCountByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId)).and(PM_PROJECT_MEMBER.ROLE_ID.eq(ownerRoleId)));
        assertEquals(1L, ownerCount, "owner 唯一：恰好 1 条 project_owner");
        List<PmProjectMember> members = pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId)));
        boolean oldOwnerIsAdmin = false;
        boolean newOwnerIsOwner = false;
        for (PmProjectMember m : members) {
            SysRole role = sysRoleMapper.selectOneById(m.getRoleId());
            String roleCode = role == null ? null : role.getRoleCode();
            if (ownerAccount.equals(m.getAccountId())) {
                oldOwnerIsAdmin = PmPermissionCodes.ROLE_PROJECT_ADMIN.equals(roleCode);
            }
            if (secondAccount.equals(m.getAccountId())) {
                newOwnerIsOwner = PmPermissionCodes.ROLE_PROJECT_OWNER.equals(roleCode);
            }
        }
        assertTrue(oldOwnerIsAdmin, "旧 owner → project_admin");
        assertTrue(newOwnerIsOwner, "新 owner（newOwnerAccountId）→ project_owner");
        PmProject after = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        assertTrue(after.getVersion() > version, "project.version 已递增（并发的第二方必冲突）");
    }

    // ==================== ⑤ 真库回归：UPDATE/DELETE pm_project / pm_project_member 不再 1093 ====================

    @Test
    void realDb_projectAndMemberWritePaths_noMysql1093() {
        UUID projectId = createProject();
        PmProject project = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));

        // 1) 改项目设置（UPDATE pm_project + UpdateChain；原 provider 自引用子查询会 1093）
        PmProjectVO updated = pmProjectBizService.update(projectId, new PmProjectUpdateDto(project.getVersion(),
                project.getKey(), "改名后的项目", "desc", "https://git.example.com/r", "main"));
        PmProject dbAfterUpdate = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        System.out.println("[SMOKE] projectUpdate vo.name=" + updated.name() + " vo.version=" + updated.version()
                + " db.name=" + dbAfterUpdate.getName() + " db.version=" + dbAfterUpdate.getVersion());
        assertEquals("改名后的项目", updated.name());
        assertEquals(1L, updated.version(), "pm_project.version +1");

        // 2) 加两个成员并改角色（UPDATE pm_project_member；原成员子查询自引用会 1093）
        addSecondMember(projectId);
        UUID thirdAccount = UUID.randomUUID();
        PmProjectMember third = new PmProjectMember();
        third.setProjectId(projectId);
        third.setAccountId(thirdAccount);
        third.setRoleId(roleIdByCode(PmPermissionCodes.ROLE_PROJECT_MEMBER));
        third.setJoinedAt(LocalDateTime.now());
        pmProjectMemberService.save(third);
        PmProjectMember secondMember = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(secondAccount)));
        assertNotNull(secondMember);
        pmProjectMemberBizService.updateRole(projectId, secondMember.getId(),
                new PmProjectMemberUpdateDto(secondMember.getVersion(), adminRoleId));
        PmProjectMember afterRole = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ID.eq(secondMember.getId())));
        assertNotNull(afterRole);
        assertEquals(adminRoleId, afterRole.getRoleId(), "改角色成功（member → admin）");
        assertEquals(1L, afterRole.getVersion(), "成员 version +1");

        // 3) 移出成员（逻辑删 UPDATE pm_project_member）
        PmProjectMember thirdMember = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(thirdAccount)));
        assertNotNull(thirdMember);
        assertTrue(pmProjectMemberBizService.removeMember(projectId, thirdMember.getId(),
                new DeletePmProjectMemberReq(thirdMember.getVersion())));
        assertNull(pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ID.eq(thirdMember.getId()))), "移出后成员行不可见（deleted=1）");

        // 4) 删项目（逻辑删 UPDATE pm_project + 缓存失效）
        PmProject beforeDelete = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        assertTrue(pmProjectBizService.delete(projectId, new DeletePmProjectReq(beforeDelete.getVersion())));
        assertNull(pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId))),
                "逻辑删后项目不可见");
        System.out.println("[SMOKE] realDb_projectAndMemberWritePaths OK");
    }

    /** 真库诊断：所有 UpdateChain 更新路径返回 VO 必须与已提交 DB 一致（MyBatis L1 cache 回归）。 */
    @Test
    void realDb_allUpdatePaths_returnFreshVo() {
        List<String> stale = new ArrayList<>();
        UUID projectId = createProject();
        PmTaskVO task = createTask(projectId, "VO 新鲜度任务");

        // 1) 计划
        var planVo = pmPlanBizService.create(projectId, new com.ruanzh.pm.entity.dto.PmPlanCreateDto(
                "计划A", "目标A", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null));
        var planUpdated = pmPlanBizService.update(planVo.id(), new com.ruanzh.pm.entity.dto.PmPlanUpdateDto(
                planVo.version(), "计划B", "目标B", null, null, null));
        var planDb = pmPlanMapper.selectOneByQuery(QueryWrapper.create().where(PM_PLAN.ID.eq(planVo.id())));
        System.out.println("[SMOKE] planUpdate vo=" + planUpdated.name() + "/v" + planUpdated.version()
                + " db=" + planDb.getName() + "/v" + planDb.getVersion());
        if (!planDb.getName().equals(planUpdated.name()) || !planDb.getVersion().equals(planUpdated.version())) {
            stale.add("plan");
        }

        // 2) 项目覆盖状态
        var stateVo = pmTaskStateBizService.createOverride(projectId,
                new com.ruanzh.pm.entity.dto.PmTaskStateCreateDto("custom", "自定义态", "#123456", "active", 99));
        var stateUpdated = pmTaskStateBizService.update(stateVo.id(),
                new com.ruanzh.pm.entity.dto.PmTaskStateUpdateDto(stateVo.version(), "自定义态B", "#654321", "active", 98));
        var stateDb = pmTaskStateMapper.selectOneByQuery(QueryWrapper.create().where(PM_TASK_STATE.ID.eq(stateVo.id())));
        System.out.println("[SMOKE] stateUpdate vo=" + stateUpdated.name() + "/v" + stateUpdated.version()
                + " db=" + stateDb.getName() + "/v" + stateDb.getVersion());
        if (!stateDb.getName().equals(stateUpdated.name()) || !stateDb.getVersion().equals(stateUpdated.version())) {
            stale.add("state");
        }

        // 3) Bad Case
        var bcVo = pmBadCaseBizService.create(new com.ruanzh.pm.entity.dto.PmBadCaseCreateDto(
                projectId, task.id(), null, null, "错误内容A", "经验A", PmStatus.BADCASE_SOURCE_BACKEND, null, null, null));
        var bcUpdated = pmBadCaseBizService.update(bcVo.id(), new com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto(
                bcVo.version(), "错误内容B", "经验B", PmStatus.BADCASE_SOURCE_BACKEND, null, null));
        var bcDb = pmBadCaseMapper.selectOneByQuery(QueryWrapper.create().where(PM_BAD_CASE.ID.eq(bcVo.id())));
        System.out.println("[SMOKE] badCaseUpdate vo=" + bcUpdated.content() + "/v" + bcUpdated.version()
                + " db=" + bcDb.getContent() + "/v" + bcDb.getVersion());
        if (!bcDb.getContent().equals(bcUpdated.content()) || !bcDb.getVersion().equals(bcUpdated.version())) {
            stale.add("badCase");
        }

        // 4) 成员改角色
        addSecondMember(projectId);
        var secondMember = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))
                .and(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(secondAccount)));
        var memberUpdated = pmProjectMemberBizService.updateRole(projectId, secondMember.getId(),
                new com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto(secondMember.getVersion(), adminRoleId));
        var memberDb = pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ID.eq(secondMember.getId())));
        System.out.println("[SMOKE] memberRoleUpdate vo=" + memberUpdated.roleCode() + "/v" + memberUpdated.version()
                + " dbRoleIdEq=" + adminRoleId.equals(memberDb.getRoleId()) + "/v" + memberDb.getVersion());
        if (!memberDb.getVersion().equals(memberUpdated.version())) {
            stale.add("memberRole");
        }

        // 5) owner 转让返回 VO
        PmProject p = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        var transferred = pmProjectMemberBizService.transferOwner(projectId,
                new com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto(p.getVersion(), secondAccount));
        PmProject pAfter = pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        System.out.println("[SMOKE] transferOwner vo.version=" + transferred.version()
                + " db.version=" + pAfter.getVersion());
        if (!pAfter.getVersion().equals(transferred.version())) {
            stale.add("transferOwner");
        }
        assertTrue(stale.isEmpty(), "以下更新路径返回 VO 为旧值（MyBatis L1 cache）: " + stale);
    }
}
