package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMemberManage;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmProjectMemberManageService;
import com.ruanzh.pm.service.PmProjectMemberService;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 复审阻断-1 修复的<b>行为级</b>测试：到期懒判定置 {@code expired} 必须在独立 REQUIRES_NEW 事务提交，
 * 不能随 {@code decide} 外层事务（抛 400 时的回滚）一起被撤销。
 *
 * <p>用内存事务管理器 {@link StagedTxManager} 真实驱动 Spring {@link TransactionTemplate}：
 * 事务内对 {@code UpdateChain.update()} 的写入先「暂存」在当前事务栈顶，<b>commit 才落到内存记录</b>，
 * rollback 则丢弃——模拟数据库事务语义。外层模板（PROPAGATION_REQUIRED）代表 {@code decide} 的
 * {@code @Transactional}，异常时回滚；expired 的 UPDATE 若与 decide 同事务会被丢弃（旧实现的 bug），
 * REQUIRES_NEW 提交后则保留。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class PmJoinRequestExpireTxTest {

    /** 记录 doBegin(propagation)/doCommit/doRollback 事件 + 按事务暂存/提交/丢弃写入的内存事务管理器。 */
    static class StagedTxManager extends AbstractPlatformTransactionManager {
        final List<String> events = new ArrayList<>();
        /** 每个活跃事务暂存的写入操作（栈顶 = 当前事务）。 */
        final Deque<List<Runnable>> staged = new ArrayDeque<>();

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            events.add("begin:" + definition.getPropagationBehavior());
            staged.push(new ArrayList<>());
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            events.add("commit");
            List<Runnable> ops = staged.pop();
            ops.forEach(Runnable::run);
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            events.add("rollback");
            staged.pop();
        }

        /** 在「当前事务」暂存写入；无事务时直接应用（等价 auto-commit）。 */
        void stage(Runnable op) {
            if (staged.isEmpty()) {
                op.run();
            } else {
                staged.peek().add(op);
            }
        }
    }

    private final UUID projectId = UUID.randomUUID();
    private final UUID recordId = UUID.randomUUID();
    private final UUID currentAccountId = UUID.randomUUID();

    private PmProjectMemberManageService manageService;
    private PmProjectMemberManageMapper manageMapper;
    private StagedTxManager txManager;
    private PmProjectMemberManageBizService service;

    /** 内存中的 manage 记录（模拟数据库行）。 */
    private PmProjectMemberManage row;
    /** FOR UPDATE 当前读时返回的值（模拟并发已提交的最新状态）；null 表示用 row。 */
    private PmProjectMemberManage forUpdateResult;
    private boolean sawForUpdateQuery;

    private UUID otherAccountId() {
        return UUID.nameUUIDFromBytes("applicant".getBytes());
    }

    @BeforeEach
    void setUp() {
        manageService = mock(PmProjectMemberManageService.class);
        manageMapper = mock(PmProjectMemberManageMapper.class);
        PmProjectMemberService memberService = mock(PmProjectMemberService.class);
        PmProjectMemberMapper memberMapper = mock(PmProjectMemberMapper.class);
        PmProjectMapper projectMapper = mock(PmProjectMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        ProjectPermissionService permissionService = mock(ProjectPermissionService.class);
        PmProjectMemberBizService memberBizService = mock(PmProjectMemberBizService.class);

        row = new PmProjectMemberManage();
        row.setId(recordId);
        row.setProjectId(projectId);
        row.setType(PmStatus.JOIN_TYPE_APPLY);
        row.setStatus(PmStatus.JOIN_STATUS_PENDING);
        row.setRequestedBy(otherAccountId());
        row.setAccountId(otherAccountId());
        row.setExpiresAt(LocalDateTime.now().minusMinutes(5));
        row.setVersion(0L);
        row.setDeleted(0);

        txManager = new StagedTxManager();
        @SuppressWarnings("unchecked")
        ObjectProvider<PlatformTransactionManager> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(txManager);

        service = new PmProjectMemberManageBizService(manageService, manageMapper, memberService, memberMapper,
                projectMapper, roleMapper, mock(PmAccountNameResolver.class), permissionService,
                memberBizService, provider, mock(com.ruanzh.sys.dao.SysAccountMapper.class));
        when(permissionService.requireCurrentAccountId()).thenReturn(currentAccountId);
        when(projectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(new PmProject());
        when(memberMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);

        when(manageMapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            QueryWrapper wrapper = inv.getArgument(0);
            String sql = wrapper.toSQL();
            if (sql.contains("FOR UPDATE")) {
                sawForUpdateQuery = true;
                return forUpdateResult;
            }
            return row;
        });
    }

    /** 用内存暂存语义模拟 UpdateChain 条件更新（WHERE id + version + status=pending + deleted=0）。 */
    @SuppressWarnings("unchecked")
    private UpdateChain<PmProjectMemberManage> stagedChain(boolean forceZeroRows) {
        UpdateChain<PmProjectMemberManage> chain = mock(UpdateChain.class);
        Map<String, Object> sets = new LinkedHashMap<>();
        Map<String, Object> conditions = new LinkedHashMap<>();
        when(chain.set(any(QueryColumn.class), any())).thenAnswer(inv -> {
            sets.put(((QueryColumn) inv.getArgument(0)).getName(), inv.getArgument(1));
            return chain;
        });
        when(chain.where(any(QueryCondition.class))).thenAnswer(inv -> {
            QueryCondition c = inv.getArgument(0);
            conditions.put(c.getColumn().getName(), c.getValue());
            return chain;
        });
        when(chain.and(any(QueryCondition.class))).thenAnswer(inv -> {
            QueryCondition c = inv.getArgument(0);
            conditions.put(c.getColumn().getName(), c.getValue());
            return chain;
        });
        when(chain.update()).thenAnswer(inv -> {
            if (forceZeroRows) {
                return false;
            }
            boolean matched = recordId.equals(conditions.get("id"))
                    && row.getVersion() != null && conditions.get("version") instanceof Number v
                    && row.getVersion() == v.longValue()
                    && PmStatus.JOIN_STATUS_PENDING.equals(conditions.get("status"))
                    && row.getStatus() != null && row.getStatus().equals(conditions.get("status"))
                    && Integer.valueOf(0).equals(conditions.get("deleted"))
                    && Integer.valueOf(0).equals(row.getDeleted());
            if (!matched) {
                return false;
            }
            Map<String, Object> applied = new LinkedHashMap<>(sets);
            txManager.stage(() -> {
                if (applied.get("status") != null) {
                    row.setStatus((String) applied.get("status"));
                }
                row.setVersion((row.getVersion() == null ? 0 : row.getVersion()) + 1);
            });
            return true;
        });
        return chain;
    }

    private void runDecideInOuterTx(UpdateChain<PmProjectMemberManage> chain) {
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            TransactionTemplate outer = new TransactionTemplate(txManager);
            BusinessException ex = assertThrows(BusinessException.class, () -> outer.execute(status -> {
                // 代表 @Transactional(rollbackFor = Exception.class) 的 decide：抛异常 → 外层回滚
                service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null));
                return null;
            }));
            assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
            assertTrue(ex.getMessage().contains("该申请已过期"), ex.getMessage());
        }
    }

    @Test
    void expiredDecide_marksExpiredInRequiresNewCommitted_beforeOuterRollback_andSecondDecide409() {
        runDecideInOuterTx(stagedChain(false));

        // 1) 事务事件：外层 REQUIRED 回滚，expired 在 REQUIRES_NEW 独立事务里已 commit
        assertEquals(List.of("begin:0", "begin:3", "commit", "rollback"), txManager.events,
                "expired UPDATE 必须在 REQUIRES_NEW 事务提交（begin:3 → commit），外层 REQUIRED 再 rollback");

        // 2) 内存「数据库」持久化：expired 没有被外层回滚撤销
        PmProjectMemberManage persisted = manageMapper.selectOneByQuery(QueryWrapper.create());
        assertEquals(PmStatus.JOIN_STATUS_EXPIRED, persisted.getStatus(),
                "过期后持久化状态必须为 expired（不能被 decide 的 400 回滚撤销）");
        assertEquals(1L, persisted.getVersion(), "条件更新带 version 条件并递增");

        // 3) 再次 decide：读到 expired → 409「该申请已处理，不可重复审批」（不再是 400 过期循环）
        TransactionTemplate outer = new TransactionTemplate(txManager);
        BusinessException second = assertThrows(BusinessException.class, () -> outer.execute(status -> {
            service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null));
            return null;
        }));
        assertEquals(ErrorCode.CONFLICT.getCode(), second.getCode());
        assertEquals("该申请已处理，不可重复审批", second.getMessage());
        assertEquals(1, txManager.events.stream().filter("begin:3"::equals).count(),
                "第二次 decide 不得再起 REQUIRES_NEW 置 expired（已是终态直接 409）");
        verify(manageService, never()).save(any(PmProjectMemberManage.class));
    }

    @Test
    void expireUpdateZeroRows_latestApproved_throws409_not400() {
        forUpdateResult = copyOf(row, PmStatus.JOIN_STATUS_APPROVED);
        UpdateChain<PmProjectMemberManage> chain = stagedChain(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmProjectMemberManage.class)).thenReturn(chain);
            TransactionTemplate outer = new TransactionTemplate(txManager);
            BusinessException ex = assertThrows(BusinessException.class, () -> outer.execute(status -> {
                service.decide(recordId, new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null));
                return null;
            }));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode(), "并发已终态 → 409 而非 400");
            assertEquals("该申请已处理，不可重复审批", ex.getMessage());
        }
        assertTrue(sawForUpdateQuery, "0 行后用 FOR UPDATE 当前读最新记录");
        assertEquals(List.of("begin:0", "begin:3", "commit", "rollback"), txManager.events,
                "REQUIRES_NEW 事务空提交后，外层因 409 回滚: " + txManager.events);
    }

    @Test
    void expireUpdateZeroRows_latestStillPending_fallsBackTo400Expired() {
        forUpdateResult = copyOf(row, PmStatus.JOIN_STATUS_PENDING);
        runDecideInOuterTx(stagedChain(true));
        assertEquals(PmStatus.JOIN_STATUS_PENDING, row.getStatus(), "0 行未改状态");
        assertTrue(txManager.events.contains("begin:3"), "仍在独立事务尝试过期");
    }

    private static PmProjectMemberManage copyOf(PmProjectMemberManage src, String status) {
        PmProjectMemberManage c = new PmProjectMemberManage();
        c.setId(src.getId());
        c.setProjectId(src.getProjectId());
        c.setAccountId(src.getAccountId());
        c.setType(src.getType());
        c.setStatus(status);
        c.setVersion(src.getVersion());
        return c;
    }
}
