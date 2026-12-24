package com.ruanzh.pm.contract;

import com.ruanzh.idempotent.IdempotentKeys;
import com.ruanzh.pm.entity.dto.DeletePmBadCaseReq;
import com.ruanzh.pm.entity.dto.DeletePmPlanReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.DeletePmTaskReq;
import com.ruanzh.pm.entity.dto.DeletePmTaskStateReq;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.dto.PmStandardEvidenceDto;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseCreateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto;
import com.ruanzh.pm.entity.dto.PmInviteCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.entity.dto.PmPlanCreateDto;
import com.ruanzh.pm.entity.dto.PmPlanUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateUpdateDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 写接口 {@code @Idempotent} 请求体（record DTO，含 UUID/LocalDate 字段）可被
 * {@code IdempotentKeys.stableJson} 稳定序列化（不会 fail-closed 503），且同一参数重复摘要一致、
 * 不同参数摘要不同（防重 key 语义成立）。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmIdempotentPayloadTest {

    private static void assertStable(Object payload) {
        String first = IdempotentKeys.stableJson(new Class<?>[]{payload.getClass()}, new Object[]{payload});
        String second = IdempotentKeys.stableJson(new Class<?>[]{payload.getClass()}, new Object[]{payload});
        assertTrue(first.contains("{"), "应序列化为 JSON 对象: " + first);
        assertEquals(first, second, "同一参数稳定摘要一致: " + payload.getClass().getSimpleName());
    }

    @Test
    void allWritePayloadDtos_areStablySerializable_byIdempotentKeys() {
        UUID id = UUID.randomUUID();
        assertStable(new PmProjectCreateDto("PROJ", "n", "d", "r", "master"));
        assertStable(new PmProjectUpdateDto(0L, "PROJ", "n", "d", "r", "master"));
        assertStable(new DeletePmProjectReq(0L));
        assertStable(new PmPlanCreateDto("p", "g", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), "planned"));
        assertStable(new PmPlanUpdateDto(1L, "p", null, null, null, null));
        assertStable(new DeletePmPlanReq(1L));
        assertStable(new PmTaskStateCreateDto("todo", "待办", "#fff", "todo", 1));
        assertStable(new PmTaskStateUpdateDto(1L, "待办", "#fff", "todo", 1));
        assertStable(new DeletePmTaskStateReq(1L));
        // 2b：成员/申请邀请/Bad Case 写接口
        assertStable(new PmProjectMemberUpdateDto(0L, id));
        assertStable(new DeletePmProjectMemberReq(0L));
        assertStable(new PmProjectOwnerTransferDto(0L, id));
        assertStable(new PmJoinRequestCreateDto("想加入"));
        assertStable(new PmJoinRequestCreateDto(null));
        assertStable(new PmInviteCreateDto(id, id, LocalDateTime.of(2026, 2, 1, 10, 0), "来帮忙"));
        assertStable(new PmJoinRequestDecisionDto(0L, "approved", id));
        assertStable(new PmBadCaseCreateDto(id, id, null, null, "内容", null,
                "backend", "test_gap", "open", "user"));
        assertStable(new PmBadCaseUpdateDto(0L, "内容", "经验", "backend", "other", "processed"));
        assertStable(new DeletePmBadCaseReq(0L));
        // 2c：任务/评论/状态/标准 写接口
        assertStable(new PmTaskCreateDto(id, "task", "标题", "backlog", "d", 3, id, null, null, 5, List.of()));
        assertStable(new PmTaskUpdateDto(0L, "标题", null, "task", null, null, id, null, null, null));
        assertStable(new DeletePmTaskReq(0L));
        assertStable(new PmTaskCommentCreateDto("hi", List.of(id), "s", "m"));
        assertStable(new PmTaskStatusUpdateDto("done", 0L, null, "s", "m"));
        assertStable(new PmTaskCommentWithStatusDto("hi", List.of(id),
                List.of(new PmStandardEvidenceDto(id, id)), "done",
                List.of(new PmStandardStatusUpdateDto(id, "passed", 0L)), 0L, "s", "m"));

        // 路径参数 + 请求体组合（Controller 方法参数）：不同 id 摘要不同
        String withIdA = IdempotentKeys.stableJson(new Class<?>[]{UUID.class, PmProjectUpdateDto.class},
                new Object[]{id, new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)});
        String withIdB = IdempotentKeys.stableJson(new Class<?>[]{UUID.class, PmProjectUpdateDto.class},
                new Object[]{UUID.randomUUID(), new PmProjectUpdateDto(0L, "PROJ", "n", null, null, null)});
        assertNotEquals(withIdA, withIdB, "不同路径参数（项目ID/计划ID）得到不同防重 key 摘要");
    }

    @Test
    void createTaskRetry_samePayloadHasSameIdempotentKey_soRetryBlockedBeforeNumAllocator() {
        UUID projectId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Class<?>[] types = {com.ruanzh.pm.entity.dto.PmTaskCreateDto.class};
        Object[] argsA = {new PmTaskCreateDto(projectId, "task", "标题", null, null, null, null, null, null, null, null)};
        Object[] argsB = {new PmTaskCreateDto(projectId, "task", "标题", null, null, null, null, null, null, null, null)};
        Object[] argsDifferent = {new PmTaskCreateDto(projectId, "task", "另一个标题", null, null, null, null, null,
                null, null, null)};
        String sig = IdempotentKeys.methodSignature(com.ruanzh.pm.entity.dto.PmTaskCreateDto.class, "create", types);
        String keyA = IdempotentKeys.build(accountId.toString(), sig, types, argsA);
        String keyRetry = IdempotentKeys.build(accountId.toString(), sig, types, argsB);
        String keyDifferent = IdempotentKeys.build(accountId.toString(), sig, types, argsDifferent);
        assertEquals(keyA, keyRetry, "相同创建请求（重试）摘要相同 → @Idempotent 拦截，不重复调用 allocator（num 不跳号）");
        assertNotEquals(keyA, keyDifferent, "不同创建请求摘要不同");
    }
}
