package com.ruanzh.pm.contract;

import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.entity.dto.DeletePmBadCaseReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.PmBadCaseCreateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseQueryDto;
import com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto;
import com.ruanzh.pm.entity.dto.PmInviteCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.dto.PmTaskActivityQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskCaseItemDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskStandardItemDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.dto.DeletePmTaskReq;
import com.ruanzh.pm.entity.dto.PmStandardEvidenceDto;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PM 阶段 2b 请求体 DTO 的 JSR-303 注解契约测试（Bean Validation 实跑）：
 * <ul>
 *     <li>Bad Case：{@code taskId} 必填（task_id NOT NULL）、{@code source} 必填（且限定来源端枚举）、
 *         content 必填、category/status/actorType 走语义常量正则；</li>
 *     <li>申请/邀请：{@code invite} 的 accountId/targetRoleId/expiresAt 必填；{@code decision} 的
 *         status 只能是 approved/rejected（expired 不可由请求指定）；</li>
 *     <li>成员/owner 写接口：{@code version}、{@code roleId}/{@code newOwnerAccountId} 必填。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class PmDtoValidationTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static Set<String> violated(Object dto) {
        return VALIDATOR.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    private static Set<String> violatedMessages(Object dto) {
        return VALIDATOR.validate(dto).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    private final UUID id = UUID.randomUUID();
    private final LocalDateTime future = LocalDateTime.now().plusDays(1);

    // ==================== Bad Case ====================

    @Test
    void badCaseCreate_requiresTaskIdAndSource_andValidatesEnums() {
        // 合法
        assertEquals(Set.of(), violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, PmStatus.BADCASE_CATEGORY_EDGE_CASE, PmStatus.BADCASE_STATUS_OPEN,
                PmStatus.ACTOR_AGENT)));
        // taskId 缺失 → 必填（task_id NOT NULL）
        assertTrue(violated(new PmBadCaseCreateDto(id, null, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, null, null, null)).contains("taskId"), "taskId 必填");
        // source 缺失 / 非法 → 必填 + 枚举校验
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null, null, null, null, null))
                .contains("source"), "source 必填");
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null, "unknown", null, null, null))
                .contains("source"), "source 非法值被拒");
        assertTrue(violatedMessages(new PmBadCaseCreateDto(id, id, null, null, "内容", null, "unknown", null, null, null))
                .stream().anyMatch(m -> m.contains("frontend")), "source 中文错误消息");
        // content 必填
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, " ", null,
                PmStatus.BADCASE_SOURCE_BACKEND, null, null, null)).contains("content"), "content 必填");
        // category / status / actorType 非法值被拒
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, "nope", null, null)).contains("category"));
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, null, "nope", null)).contains("status"));
        assertTrue(violated(new PmBadCaseCreateDto(id, id, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, null, null, "bot")).contains("actorType"));
        // projectId 必填
        assertTrue(violated(new PmBadCaseCreateDto(null, id, null, null, "内容", null,
                PmStatus.BADCASE_SOURCE_BACKEND, null, null, null)).contains("projectId"));
    }

    @Test
    void badCaseUpdateAndDelete_requireVersion_andSource() {
        assertEquals(Set.of(), violated(new PmBadCaseUpdateDto(0L, "内容", null,
                PmStatus.BADCASE_SOURCE_DOCS, null, null)));
        assertTrue(violated(new PmBadCaseUpdateDto(null, "内容", null,
                PmStatus.BADCASE_SOURCE_DOCS, null, null)).contains("version"), "version 必填");
        assertTrue(violated(new PmBadCaseUpdateDto(0L, "内容", null, null, null, null))
                .contains("source"), "source 必填");
        assertTrue(violated(new PmBadCaseUpdateDto(0L, "内容", null, "x", null, null))
                .contains("source"), "source 非法值被拒");
        assertTrue(violated(new DeletePmBadCaseReq(null)).contains("version"), "删除 version 必填");
        assertEquals(Set.of(), violated(new DeletePmBadCaseReq(0L)));
    }

    @Test
    void badCaseQuery_allFiltersOptional_butInvalidEnumRejected() {
        assertEquals(Set.of(), violated(new PmBadCaseQueryDto(null, null, null, null)));
        assertEquals(Set.of(), violated(new PmBadCaseQueryDto(id, PmStatus.BADCASE_SOURCE_CLIENT,
                PmStatus.BADCASE_CATEGORY_OTHER, PmStatus.BADCASE_STATUS_CHECKLIST)));
        assertTrue(violated(new PmBadCaseQueryDto(null, "x", null, null)).contains("source"));
        assertTrue(violated(new PmBadCaseQueryDto(null, null, "x", null)).contains("category"));
        assertTrue(violated(new PmBadCaseQueryDto(null, null, null, "x")).contains("status"));
    }

    // ==================== 申请/邀请 ====================

    @Test
    void invite_requiresAccountIdTargetRoleIdExpiresAt() {
        assertEquals(Set.of(), violated(new PmInviteCreateDto(id, id, future, "hi")));
        Set<String> missing = violated(new PmInviteCreateDto(null, null, null, null));
        assertTrue(missing.contains("accountId") && missing.contains("targetRoleId") && missing.contains("expiresAt"),
                "invite 三必填字段缺失必须报错: " + missing);
    }

    @Test
    void decision_statusOnlyApprovedOrRejected_versionRequired() {
        assertEquals(Set.of(), violated(new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_APPROVED, null)));
        assertEquals(Set.of(), violated(new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_REJECTED, id)));
        assertTrue(violated(new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_PENDING, null)).contains("status"),
                "decision 不允许 pending");
        assertTrue(violated(new PmJoinRequestDecisionDto(0L, PmStatus.JOIN_STATUS_EXPIRED, null)).contains("status"),
                "decision 不允许 expired（到期由系统懒判定置位）");
        assertTrue(violated(new PmJoinRequestDecisionDto(0L, null, null)).contains("status"));
        assertTrue(violated(new PmJoinRequestDecisionDto(null, PmStatus.JOIN_STATUS_APPROVED, null)).contains("version"));
    }

    @Test
    void joinRequestCreate_messageOptional() {
        assertEquals(Set.of(), violated(new PmJoinRequestCreateDto(null)));
        assertEquals(Set.of(), violated(new PmJoinRequestCreateDto("想加入")));
        assertTrue(violated(new PmJoinRequestCreateDto("x".repeat(501))).contains("message"), "message 长度上限 500");
    }

    // ==================== 成员 / owner 写接口 version 必填 ====================

    @Test
    void memberAndOwnerWriteDtos_requireVersion() {
        assertEquals(Set.of(), violated(new PmProjectMemberUpdateDto(0L, id)));
        assertTrue(violated(new PmProjectMemberUpdateDto(null, id)).contains("version"));
        assertTrue(violated(new PmProjectMemberUpdateDto(0L, null)).contains("roleId"));
        assertTrue(violated(new DeletePmProjectMemberReq(null)).contains("version"));
        assertEquals(Set.of(), violated(new PmProjectOwnerTransferDto(0L, id)));
        assertTrue(violated(new PmProjectOwnerTransferDto(null, id)).contains("version"));
        assertTrue(violated(new PmProjectOwnerTransferDto(0L, null)).contains("newOwnerAccountId"));
    }

    // ==================== 2c：任务/评论/状态/标准 校验契约 ====================

    @Test
    void taskCreate_requiresProjectIdTypeTitle_andValidatesTypePriority() {
        assertEquals(Set.of(), violated(new PmTaskCreateDto(id, "task", "标题", null, null, null, null, null,
                null, null, null)));
        Set<String> missing = violated(new PmTaskCreateDto(null, null, null, null, null, null, null, null, null,
                null, null));
        assertTrue(missing.containsAll(Set.of("projectId", "type", "title")), "三必填: " + missing);
        assertTrue(violated(new PmTaskCreateDto(id, "nope", "标题", null, null, null, null, null, null, null, null))
                .contains("type"), "type 只允许 epic|story|task|bug|subtask");
        assertTrue(violated(new PmTaskCreateDto(id, "task", "标题", null, null, 0, null, null, null, null, null))
                .contains("priority"), "priority 1-5");
        assertTrue(violated(new PmTaskCreateDto(id, "task", "标题", null, null, 6, null, null, null, null, null))
                .contains("priority"));
        // 初始标准/案例：content 必填
        assertTrue(violated(new PmTaskCreateDto(id, "task", "标题", null, null, null, null, null, null, null,
                List.of(new PmTaskStandardItemDto(" ", null)))).contains("standards[0].content"));
        assertTrue(violated(new PmTaskCreateDto(id, "task", "标题", null, null, null, null, null, null, null,
                List.of(new PmTaskStandardItemDto("std", List.of(new PmTaskCaseItemDto(" "))))))
                .contains("standards[0].cases[0].content"));
    }

    @Test
    void taskUpdateAndDelete_statusAndVersionRequired() {
        assertEquals(Set.of(), violated(new PmTaskUpdateDto(0L, "标题", null, "task", null, null, null, null,
                null, null)));
        Set<String> missing = violated(new PmTaskUpdateDto(null, " ", null, null, null, null, null, null, null, null));
        assertTrue(missing.containsAll(Set.of("version", "title", "type")), "version/title/type 必填: " + missing);
        assertTrue(violated(new DeletePmTaskReq(null)).contains("version"));
        assertEquals(Set.of(), violated(new DeletePmTaskReq(0L)));
    }

    @Test
    void statusUpdateAndCommentWithStatus_validation() {
        assertEquals(Set.of(), violated(new PmTaskStatusUpdateDto("done", 0L, null, null, null)));
        assertTrue(violated(new PmTaskStatusUpdateDto(" ", null, null, null, null)).containsAll(Set.of("status", "version")));

        assertEquals(Set.of(), violated(new PmTaskCommentWithStatusDto("note", null, null, "done",
                List.of(new PmStandardStatusUpdateDto(id, PmStatus.PASSED, 0L)), 0L, null, null)));
        Set<String> bad = violated(new PmTaskCommentWithStatusDto(null, null,
                List.of(new PmStandardEvidenceDto(null, null)), null,
                List.of(new PmStandardStatusUpdateDto(null, "nope", null)), null, null, null));
        assertTrue(bad.contains("evidence[0].standardId") && bad.contains("evidence[0].fileId")
                && bad.contains("standards[0].id") && bad.contains("standards[0].status")
                && bad.contains("standards[0].version"), "证据/标准必填与枚举: " + bad);
        // decision 类别：标准状态只允许 pending|passed|failed
        assertTrue(violated(new PmStandardStatusUpdateDto(id, "approved", 0L)).contains("status"));
    }

    @Test
    void commentCreate_andActivityQuery_andTaskQuery_validation() {
        assertEquals(Set.of(), violated(new PmTaskCommentCreateDto("hi", List.of(id), "s", "m")));
        assertTrue(violated(new PmTaskCommentCreateDto("hi", null, "x".repeat(129), "x".repeat(65)))
                .containsAll(Set.of("sessionId", "model")));
        assertEquals(Set.of(), violated(new PmTaskActivityQueryDto(null, null)));
        assertTrue(violated(new PmTaskActivityQueryDto(0, 101)).containsAll(Set.of("pageNum", "pageSize")));
        assertEquals(Set.of(), violated(new PmTaskQueryDto(null, null, null, null, null, null, null, null, null, null, null)));
        assertTrue(violated(new PmTaskQueryDto(null, null, null, null, null, null, null, "k".repeat(101), "t".repeat(101), 0, 101))
                .containsAll(Set.of("keyword", "titleKeyword", "pageNum", "pageSize")));
    }
}
