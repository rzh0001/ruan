package com.ruanzh.pm.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.pm.entity.dto.DeletePmBadCaseReq;
import com.ruanzh.pm.entity.dto.DeletePmPlanReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectReq;
import com.ruanzh.pm.entity.dto.DeletePmProjectMemberReq;
import com.ruanzh.pm.entity.dto.DeletePmTaskReq;
import com.ruanzh.pm.entity.dto.DeletePmTaskStateReq;
import com.ruanzh.pm.entity.dto.PmTaskActivityQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentWithStatusDto;
import com.ruanzh.pm.entity.dto.PmTaskCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskStatusUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskUpdateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseCreateDto;
import com.ruanzh.pm.entity.dto.PmBadCaseQueryDto;
import com.ruanzh.pm.entity.dto.PmBadCaseUpdateDto;
import com.ruanzh.pm.entity.dto.PmInviteCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestCreateDto;
import com.ruanzh.pm.entity.dto.PmJoinRequestDecisionDto;
import com.ruanzh.pm.entity.dto.PmPlanCreateDto;
import com.ruanzh.pm.entity.dto.PmPlanUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectCreateDto;
import com.ruanzh.pm.entity.dto.PmProjectMemberUpdateDto;
import com.ruanzh.pm.entity.dto.PmProjectOwnerTransferDto;
import com.ruanzh.pm.entity.dto.PmProjectQueryDto;
import com.ruanzh.pm.entity.dto.PmProjectUpdateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateCreateDto;
import com.ruanzh.pm.entity.dto.PmTaskStateUpdateDto;
import com.ruanzh.pm.entity.vo.PmBadCaseVO;
import com.ruanzh.pm.entity.vo.PmInviteCandidateVO;
import com.ruanzh.pm.entity.vo.PmPlanVO;
import com.ruanzh.pm.entity.vo.PmProjectMemberManageVO;
import com.ruanzh.pm.entity.vo.PmProjectMemberVO;
import com.ruanzh.pm.entity.vo.PmProjectVO;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.entity.vo.PmTaskContextVO;
import com.ruanzh.pm.entity.vo.PmTaskDetailVO;
import com.ruanzh.pm.entity.vo.PmTaskStateVO;
import com.ruanzh.pm.entity.vo.PmTaskVO;
import com.ruanzh.pm.entity.vo.PmUploadVO;
import com.ruanzh.pm.service.biz.PmBadCaseBizService;
import com.ruanzh.pm.service.biz.PmPlanBizService;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberManageBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.pm.service.biz.PmTaskStateBizService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 三个 PM Controller 的委派与 {@code Result} 包装单测（直接调方法，不起 Spring MVC）：
 * 每个端点把入参原样交给对应 BizService，并把返回值包成 {@code Result{code=200, data=...}}；
 * 写接口（含 version/请求体）参数透传正确。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmControllerDelegateTest {

    private final UUID projectId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();

    @Test
    void projectController_delegatesAllFiveEndpoints_andWrapsInResult() {
        PmProjectBizService biz = mock(PmProjectBizService.class);
        PmProjectController controller = new PmProjectController(biz,
                mock(com.ruanzh.pm.service.biz.PmProjectOverviewBizService.class));
        PmProjectVO vo = new PmProjectVO(projectId, "PROJ", "项目", "d", "r",
                LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(), UUID.randomUUID(), 0L, 0, 0);
        PmProjectCreateDto createDto = new PmProjectCreateDto("PROJ", "项目", "d", "r");
        PmProjectUpdateDto updateDto = new PmProjectUpdateDto(0L, "PROJ", "项目", "d", "r");
        DeletePmProjectReq deleteReq = new DeletePmProjectReq(0L);
        Page<PmProjectVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(vo));

        when(biz.create(createDto)).thenReturn(vo);
        when(biz.page(org.mockito.ArgumentMatchers.any(PmProjectQueryDto.class))).thenReturn(page);
        when(biz.detail(projectId)).thenReturn(vo);
        when(biz.update(projectId, updateDto)).thenReturn(vo);
        when(biz.delete(projectId, deleteReq)).thenReturn(true);

        PmProjectQueryDto queryDto = new PmProjectQueryDto("kw", 1, 10, null);

        Result<PmProjectVO> created = controller.create(createDto);
        assertEquals(200, created.getCode());
        assertSame(vo, created.getData());
        verify(biz).create(createDto);

        Result<Page<PmProjectVO>> paged = controller.page(queryDto);
        assertEquals(200, paged.getCode());
        assertSame(page, paged.getData());
        verify(biz).page(queryDto);

        Result<PmProjectVO> detail = controller.detail(projectId);
        assertSame(vo, detail.getData());
        verify(biz).detail(projectId);

        Result<PmProjectVO> updated = controller.update(projectId, updateDto);
        assertSame(vo, updated.getData());
        verify(biz).update(projectId, updateDto);

        Result<Boolean> deleted = controller.delete(projectId, deleteReq);
        assertEquals(200, deleted.getCode());
        assertEquals(Boolean.TRUE, deleted.getData());
        verify(biz).delete(projectId, deleteReq);
    }

    @Test
    void planController_delegatesAllFourEndpoints_andWrapsInResult() {
        PmPlanBizService biz = mock(PmPlanBizService.class);
        PmPlanController controller = new PmPlanController(biz);
        PmPlanVO vo = new PmPlanVO(id, projectId, "迭代", "目标", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31), "planned", LocalDateTime.now(), UUID.randomUUID(),
                LocalDateTime.now(), UUID.randomUUID(), 0L);
        PmPlanCreateDto createDto = new PmPlanCreateDto("迭代", "目标",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null);
        PmPlanUpdateDto updateDto = new PmPlanUpdateDto(0L, "迭代", "目标",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null);
        DeletePmPlanReq deleteReq = new DeletePmPlanReq(0L);

        when(biz.list(projectId)).thenReturn(List.of(vo));
        when(biz.create(projectId, createDto)).thenReturn(vo);
        when(biz.update(id, updateDto)).thenReturn(vo);
        when(biz.delete(id, deleteReq)).thenReturn(true);

        Result<List<PmPlanVO>> list = controller.list(projectId);
        assertEquals(1, list.getData().size());
        verify(biz).list(projectId);

        Result<PmPlanVO> created = controller.create(projectId, createDto);
        assertSame(vo, created.getData());
        verify(biz).create(projectId, createDto);

        Result<PmPlanVO> updated = controller.update(id, updateDto);
        assertSame(vo, updated.getData());
        verify(biz).update(id, updateDto);

        Result<Boolean> deleted = controller.delete(id, deleteReq);
        assertEquals(Boolean.TRUE, deleted.getData());
        verify(biz).delete(id, deleteReq);
    }

    @Test
    void taskStateController_delegatesAllFourEndpoints_andWrapsInResult() {
        PmTaskStateBizService biz = mock(PmTaskStateBizService.class);
        PmTaskStateController controller = new PmTaskStateController(biz);
        PmTaskStateVO vo = new PmTaskStateVO(id, projectId, "todo", "待办", "#fff", "todo", 1,
                LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(), UUID.randomUUID(), 0L);
        PmTaskStateCreateDto createDto = new PmTaskStateCreateDto("todo", "待办", "#fff", "todo", 1);
        PmTaskStateUpdateDto updateDto = new PmTaskStateUpdateDto(0L, "待办", "#fff", "todo", 1);
        DeletePmTaskStateReq deleteReq = new DeletePmTaskStateReq(0L);

        when(biz.listEffective(projectId)).thenReturn(List.of(vo));
        when(biz.createOverride(projectId, createDto)).thenReturn(vo);
        when(biz.update(id, updateDto)).thenReturn(vo);
        when(biz.delete(id, deleteReq)).thenReturn(true);

        Result<List<PmTaskStateVO>> list = controller.list(projectId);
        assertEquals(1, list.getData().size());
        verify(biz).listEffective(projectId);

        Result<PmTaskStateVO> created = controller.create(projectId, createDto);
        assertSame(vo, created.getData());
        verify(biz).createOverride(projectId, createDto);

        Result<PmTaskStateVO> updated = controller.update(id, updateDto);
        assertSame(vo, updated.getData());
        verify(biz).update(id, updateDto);

        Result<Boolean> deleted = controller.delete(id, deleteReq);
        assertEquals(Boolean.TRUE, deleted.getData());
        verify(biz).delete(id, deleteReq);
    }

    @Test
    void memberController_delegatesAllEightEndpoints_andWrapsInResult() {
        PmProjectMemberBizService memberBiz = mock(PmProjectMemberBizService.class);
        PmProjectMemberManageBizService manageBiz = mock(PmProjectMemberManageBizService.class);
        PmMemberController controller = new PmMemberController(memberBiz, manageBiz);
        PmProjectMemberVO memberVo = new PmProjectMemberVO(id, projectId, UUID.randomUUID(), UUID.randomUUID(),
                "project_member", LocalDateTime.now(), LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(),
                UUID.randomUUID(), 0L, "成员");
        PmProjectMemberManageVO manageVo = new PmProjectMemberManageVO(id, projectId, UUID.randomUUID(), "apply",
                "pending", UUID.randomUUID(), null, null, null, null, null, LocalDateTime.now(), UUID.randomUUID(),
                LocalDateTime.now(), UUID.randomUUID(), 0L, "申请人", "发起人");
        PmProjectVO projectVo = new PmProjectVO(projectId, "PROJ", "项目", null, null,
                LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(), UUID.randomUUID(), 0L, 0, 0);
        PmProjectMemberUpdateDto roleDto = new PmProjectMemberUpdateDto(0L, UUID.randomUUID());
        DeletePmProjectMemberReq removeReq = new DeletePmProjectMemberReq(0L);
        PmProjectOwnerTransferDto transferDto = new PmProjectOwnerTransferDto(0L, UUID.randomUUID());
        PmJoinRequestCreateDto applyDto = new PmJoinRequestCreateDto("hi");
        PmInviteCreateDto inviteDto = new PmInviteCreateDto(UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.now().plusDays(1), null);
        PmJoinRequestDecisionDto decisionDto = new PmJoinRequestDecisionDto(0L, "approved", null);
        PmInviteCandidateVO candidate = new PmInviteCandidateVO(UUID.randomUUID(), "张三", "zhangsan");

        when(memberBiz.listMembers(projectId)).thenReturn(List.of(memberVo));
        when(memberBiz.updateRole(projectId, id, roleDto)).thenReturn(memberVo);
        when(memberBiz.removeMember(projectId, id, removeReq)).thenReturn(true);
        when(memberBiz.transferOwner(projectId, transferDto)).thenReturn(projectVo);
        when(manageBiz.apply(projectId, applyDto)).thenReturn(manageVo);
        when(manageBiz.invite(projectId, inviteDto)).thenReturn(manageVo);
        when(manageBiz.searchInviteCandidates(projectId, "张")).thenReturn(List.of(candidate));
        when(manageBiz.list(projectId)).thenReturn(List.of(manageVo));
        when(manageBiz.decide(id, decisionDto)).thenReturn(manageVo);

        assertEquals(1, controller.listMembers(projectId).getData().size());
        verify(memberBiz).listMembers(projectId);
        Result<PmProjectMemberVO> updated = controller.updateMemberRole(projectId, id, roleDto);
        assertEquals(200, updated.getCode());
        assertSame(memberVo, updated.getData());
        verify(memberBiz).updateRole(projectId, id, roleDto);
        assertEquals(Boolean.TRUE, controller.removeMember(projectId, id, removeReq).getData());
        verify(memberBiz).removeMember(projectId, id, removeReq);
        assertSame(projectVo, controller.transferOwner(projectId, transferDto).getData());
        verify(memberBiz).transferOwner(projectId, transferDto);
        assertSame(manageVo, controller.apply(projectId, applyDto).getData());
        verify(manageBiz).apply(projectId, applyDto);
        assertSame(manageVo, controller.invite(projectId, inviteDto).getData());
        verify(manageBiz).invite(projectId, inviteDto);
        assertEquals(1, controller.inviteCandidates(projectId, "张").getData().size());
        verify(manageBiz).searchInviteCandidates(projectId, "张");
        assertEquals(1, controller.listJoinRequests(projectId).getData().size());
        verify(manageBiz).list(projectId);
        assertSame(manageVo, controller.decide(id, decisionDto).getData());
        verify(manageBiz).decide(id, decisionDto);
    }

    @Test
    void badCaseController_delegatesAllFourEndpoints_andWrapsInResult() {
        PmBadCaseBizService biz = mock(PmBadCaseBizService.class);
        PmBadCaseController controller = new PmBadCaseController(biz);
        PmBadCaseVO vo = new PmBadCaseVO(id, projectId, UUID.randomUUID(), null, "内容", "经验", "backend",
                "test_gap", "open", null, "user", LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(),
                UUID.randomUUID(), 0L);
        PmBadCaseQueryDto queryDto = new PmBadCaseQueryDto(projectId, null, null, null);
        PmBadCaseCreateDto createDto = new PmBadCaseCreateDto(projectId, UUID.randomUUID(), null, null,
                "内容", "经验", "backend", null, null, null);
        PmBadCaseUpdateDto updateDto = new PmBadCaseUpdateDto(0L, "内容", null, "backend", null, null);
        DeletePmBadCaseReq deleteReq = new DeletePmBadCaseReq(0L);

        when(biz.search(queryDto)).thenReturn(List.of(vo));
        when(biz.create(createDto)).thenReturn(vo);
        when(biz.update(id, updateDto)).thenReturn(vo);
        when(biz.delete(id, deleteReq)).thenReturn(true);

        assertEquals(1, controller.search(queryDto).getData().size());
        verify(biz).search(queryDto);
        assertSame(vo, controller.create(createDto).getData());
        verify(biz).create(createDto);
        assertSame(vo, controller.update(id, updateDto).getData());
        verify(biz).update(id, updateDto);
        assertEquals(Boolean.TRUE, controller.delete(id, deleteReq).getData());
        verify(biz).delete(id, deleteReq);
    }

    @Test
    void taskController_delegatesAllTenEndpoints_andWrapsInResult() {
        PmTaskBizService taskBiz = mock(PmTaskBizService.class);
        PmTaskActivityBizService activityBiz = mock(PmTaskActivityBizService.class);
        PmTaskController controller = new PmTaskController(taskBiz, activityBiz);
        PmTaskVO taskVo = new PmTaskVO(id, projectId, 1, "PROJ-1", "task", "标题", null, "backlog", 3,
                null, UUID.randomUUID(), null, null, null, LocalDateTime.now(), UUID.randomUUID(),
                LocalDateTime.now(), UUID.randomUUID(), 0L, 0, 0, null, null, null, null, null);
        PmTaskDetailVO detail = new PmTaskDetailVO(taskVo, List.of(), null, null);
        PmTaskContextVO ctx = new PmTaskContextVO(taskVo, List.of(), null, null, List.of(), List.of(), List.of(), List.of());
        PmTaskActivityVO actVo = new PmTaskActivityVO(UUID.randomUUID(), projectId, id, "comment", UUID.randomUUID(),
                "user", "hi", null, null, null, LocalDateTime.now(), UUID.randomUUID(), LocalDateTime.now(),
                UUID.randomUUID(), 0L, "操作者");
        Page<PmTaskVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(taskVo));
        Page<PmTaskActivityVO> actPage = new Page<>(1, 10, 1);
        actPage.setRecords(List.of(actVo));

        PmTaskQueryDto queryDto = new PmTaskQueryDto(null, null, null, null, null, null, null, null, null, 1, 10);
        PmTaskCreateDto createDto = new PmTaskCreateDto(projectId, "task", "t", null, null, null, null, null, null, null, null);
        PmTaskUpdateDto updateDto = new PmTaskUpdateDto(0L, "t", null, "task", null, null, null, null, null, null);
        DeletePmTaskReq deleteReq = new DeletePmTaskReq(0L);
        PmTaskActivityQueryDto actQuery = new PmTaskActivityQueryDto(1, 10);
        PmTaskCommentCreateDto commentDto = new PmTaskCommentCreateDto("hi", null, null, null);
        PmTaskStatusUpdateDto statusDto = new PmTaskStatusUpdateDto("done", 0L, null, null, null);
        PmTaskCommentWithStatusDto withStatusDto = new PmTaskCommentWithStatusDto("hi", null, null, null, null, null, null, null);

        when(taskBiz.page(queryDto)).thenReturn(page);
        when(taskBiz.detail(id)).thenReturn(detail);
        when(taskBiz.create(createDto)).thenReturn(taskVo);
        when(taskBiz.update(id, updateDto)).thenReturn(taskVo);
        when(taskBiz.delete(id, deleteReq)).thenReturn(true);
        when(taskBiz.context(id)).thenReturn(ctx);
        when(activityBiz.pageActivities(id, actQuery)).thenReturn(actPage);
        when(activityBiz.comment(id, commentDto)).thenReturn(actVo);
        when(taskBiz.changeStatus(id, statusDto)).thenReturn(taskVo);
        when(taskBiz.commentWithStatus(id, withStatusDto)).thenReturn(detail);

        assertEquals(page, controller.page(queryDto).getData());
        assertEquals(detail, controller.detail(id).getData());
        assertEquals(taskVo, controller.create(createDto).getData());
        assertEquals(taskVo, controller.update(id, updateDto).getData());
        assertEquals(Boolean.TRUE, controller.delete(id, deleteReq).getData());
        assertEquals(ctx, controller.context(id).getData());
        assertEquals(actPage, controller.activities(id, actQuery).getData());
        assertEquals(actVo, controller.comment(id, commentDto).getData());
        assertEquals(taskVo, controller.changeStatus(id, statusDto).getData());
        assertEquals(detail, controller.commentWithStatus(id, withStatusDto).getData());
        verify(taskBiz).page(queryDto);
        verify(taskBiz).detail(id);
        verify(taskBiz).create(createDto);
        verify(taskBiz).update(id, updateDto);
        verify(taskBiz).delete(id, deleteReq);
        verify(taskBiz).context(id);
        verify(activityBiz).pageActivities(id, actQuery);
        verify(activityBiz).comment(id, commentDto);
        verify(taskBiz).changeStatus(id, statusDto);
        verify(taskBiz).commentWithStatus(id, withStatusDto);
    }

    @Test
    void attachmentController_uploadDelegates_wrapsResult_andDownloadStreamsFile() throws IOException {
        PmTaskAttachmentBizService attachmentBiz = mock(PmTaskAttachmentBizService.class);
        PmAttachmentController controller = new PmAttachmentController(attachmentBiz);
        PmUploadVO uploadVo = new PmUploadVO(id, "a.png", 3L, "image/png", UUID.randomUUID(), "task",
                projectId, "/api/pm/attachment/x/download");
        org.springframework.web.multipart.MultipartFile file = mock(org.springframework.web.multipart.MultipartFile.class);
        when(attachmentBiz.upload(projectId, "task", id, file)).thenReturn(uploadVo);

        Result<PmUploadVO> result = controller.upload(projectId, "task", id, file);
        assertEquals(200, result.getCode());
        assertSame(uploadVo, result.getData());
        verify(attachmentBiz).upload(projectId, "task", id, file);

        org.springframework.mock.web.MockHttpServletResponse response =
                new org.springframework.mock.web.MockHttpServletResponse();
        when(attachmentBiz.resolveDownload(id)).thenReturn(new PmTaskAttachmentBizService.PmAttachmentDownload(
                "报告.pdf", "application/pdf", 3L, new ByteArrayInputStream("abc".getBytes())));
        controller.download(id, response);
        assertEquals("application/pdf", response.getContentType());
        org.junit.jupiter.api.Assertions.assertTrue(response.getHeader("Content-Disposition").contains("attachment"));
        assertEquals("3", response.getHeader("Content-Length"));
        assertEquals("abc", response.getContentAsString());
        verify(attachmentBiz).resolveDownload(id);
    }
}
