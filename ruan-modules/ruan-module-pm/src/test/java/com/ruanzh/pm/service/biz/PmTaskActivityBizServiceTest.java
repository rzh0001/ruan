package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.dto.PmTaskActivityQueryDto;
import com.ruanzh.pm.entity.dto.PmTaskCommentCreateDto;
import com.ruanzh.pm.entity.vo.PmTaskActivityVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskActivityBizService} 单测（Mockito，不连 DB）：§4.5 / §4.6 的活动历史分页与评论端点：
 * 活动分页（任务可见性 + created 倒序 + 分页）、评论（pm:task:comment 判权；note/attachmentIds 至少一项非空 400；
 * 生成 operation=comment 活动；附件挂 owner_type=activity + 幂等复用；活动只追加）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskActivityBizServiceTest {

    @Mock
    private PmTaskActivityMapper pmTaskActivityMapper;
    @Mock
    private PmTaskMapper pmTaskMapper;
    @Mock
    private PmTaskAttachmentBizService pmTaskAttachmentBizService;
    @Mock
    private PmTaskActivityLog pmTaskActivityLog;
    @Mock
    private ProjectPermissionService projectPermissionService;
    @Mock
    private PmTaskNotificationPublisher pmTaskNotificationPublisher;

    private PmTaskActivityBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final UUID activityId = UUID.randomUUID();
    private final UUID fileId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmTaskActivityBizService(pmTaskActivityMapper, pmTaskMapper, pmTaskAttachmentBizService,
                pmTaskActivityLog, org.mockito.Mockito.mock(PmAccountNameResolver.class), projectPermissionService,
                pmTaskNotificationPublisher);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(accountId);
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        when(projectPermissionService.requireVisibleProject(projectId)).thenReturn(new com.ruanzh.pm.entity.PmProject());
    }

    private PmTask task() {
        PmTask t = new PmTask();
        t.setId(taskId);
        t.setProjectId(projectId);
        t.setNum(1);
        t.setType(PmStatus.TYPE_TASK);
        t.setTitle("t");
        t.setStatus(PmStatus.BACKLOG);
        t.setVersion(0L);
        return t;
    }

    private PmTaskActivity activity(String operation) {
        PmTaskActivity a = new PmTaskActivity();
        a.setId(activityId);
        a.setProjectId(projectId);
        a.setTaskId(taskId);
        a.setOperation(operation);
        a.setActorId(accountId);
        a.setActorType(PmStatus.ACTOR_USER);
        a.setBody("评论");
        a.setVersion(0L);
        return a;
    }

    // ==================== GET /api/pm/task/{id}/activities ====================

    @Test
    void pageActivities_returnsPagedActivities_orderedByCreatedDesc() {
        Page<PmTaskActivity> dbPage = new Page<>(2, 15, 31);
        dbPage.setRecords(List.of(activity(PmStatus.OP_COMMENT)));
        when(pmTaskActivityMapper.paginate(any(Page.class), any(QueryWrapper.class))).thenReturn(dbPage);

        Page<PmTaskActivityVO> result = service.pageActivities(taskId, new PmTaskActivityQueryDto(2, 15));

        assertEquals(2, result.getPageNumber());
        assertEquals(15, result.getPageSize());
        assertEquals(31, result.getTotalRow());
        assertEquals(1, result.getRecords().size());
        assertEquals(activityId, result.getRecords().get(0).id());
        assertEquals(PmStatus.OP_COMMENT, result.getRecords().get(0).operation());
        verify(projectPermissionService).requireVisibleProject(projectId);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskActivityMapper).paginate(any(Page.class), captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`task_id` =") && sql.contains("`created` DESC"),
                "按 task_id 查询、created 倒序: " + sql);
    }

    @Test
    void pageActivities_taskNotFound404_orProjectNotVisible404() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.pageActivities(taskId, null));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见"))
                .when(projectPermissionService).requireVisibleProject(projectId);
        BusinessException exProj = assertThrows(BusinessException.class,
                () -> service.pageActivities(taskId, null));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exProj.getCode());
    }

    // ==================== POST /api/pm/task/{id}/comments ====================

    @Test
    void comment_withNoteAndAttachments_writesCommentActivity_andLinksActivityOwner() {
        when(pmTaskActivityLog.append(taskId, projectId, PmStatus.OP_COMMENT, "评论内容", null, "s", "m"))
                .thenReturn(activity(PmStatus.OP_COMMENT));

        PmTaskActivityVO vo = service.comment(taskId, new PmTaskCommentCreateDto("评论内容", List.of(fileId),
                "s", "m"));

        assertEquals(activityId, vo.id());
        assertEquals(PmStatus.OP_COMMENT, vo.operation());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.TASK_COMMENT);
        verify(pmTaskAttachmentBizService).linkFiles(projectId, PmStatus.OWNER_ACTIVITY, activityId,
                List.of(fileId));
        verify(pmTaskNotificationPublisher).publishCommented(any(PmTask.class), eq(accountId), eq(activityId));
    }

    @Test
    void comment_attachmentsOnly_noNote_stillAllowed_andNoAttachmentsSkipsLink() {
        when(pmTaskActivityLog.append(eq(taskId), eq(projectId), eq(PmStatus.OP_COMMENT), eq(null), eq(null),
                eq(null), eq(null))).thenReturn(activity(PmStatus.OP_COMMENT));

        service.comment(taskId, new PmTaskCommentCreateDto(null, List.of(fileId), null, null));
        verify(pmTaskAttachmentBizService).linkFiles(projectId, PmStatus.OWNER_ACTIVITY, activityId,
                List.of(fileId));

        org.mockito.Mockito.clearInvocations(pmTaskAttachmentBizService);
        service.comment(taskId, new PmTaskCommentCreateDto("只有文字", null, null, null));
        verify(pmTaskAttachmentBizService, never()).linkFiles(any(), anyString(), any(), anyList());
    }

    @Test
    void comment_noteAndAttachmentsBothEmpty400() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.comment(taskId, new PmTaskCommentCreateDto("  ", null, null, null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("至少填写一项"), ex.getMessage());
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());
        verify(pmTaskNotificationPublisher, never()).publishCommented(any(), any(), any());
    }

    @Test
    void comment_taskNotFound404_permission403() {
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class,
                () -> service.comment(taskId, new PmTaskCommentCreateDto("n", null, null, null)));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:task:comment"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.TASK_COMMENT);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.comment(taskId, new PmTaskCommentCreateDto("n", null, null, null)));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
    }

    @Test
    void toVo_neverExposesDeletedFields() {
        assertNotNull(PmTaskActivityLog.toVo(activity(PmStatus.OP_EDIT), "老八"));
        for (var comp : PmTaskActivityVO.class.getRecordComponents()) {
            assertTrue(!"deleted".equals(comp.getName()) && !"deleteTime".equals(comp.getName()),
                    "VO 不得暴露 deleted/deleteTime");
        }
    }
}
