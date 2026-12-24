package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmTaskCaseMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmTaskCase;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.dto.PmStandardStatusUpdateDto;
import com.ruanzh.pm.entity.vo.PmTaskStandardVO;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmTaskStandardTableDef.PM_TASK_STANDARD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskStandardBizService} 单测：验收标准状态勾选（pending|passed|failed，无 DoD 门禁）：
 * 逐条按 id + version 条件更新（命中 0 行 → 409）、标准不属于该任务 → 400、同状态幂等跳过、
 * 变更写一条 {@code operation=edit} 活动（metadata 记 standard:&lt;id&gt; from→to）；listByTask 带 cases。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskStandardBizServiceTest {

    @Mock
    private PmTaskStandardMapper pmTaskStandardMapper;
    @Mock
    private PmTaskCaseMapper pmTaskCaseMapper;
    @Mock
    private PmTaskActivityLog pmTaskActivityLog;

    private PmTaskStandardBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID standardId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmTaskStandardBizService(pmTaskStandardMapper, pmTaskCaseMapper, pmTaskActivityLog);
    }

    private PmTaskStandard standard(String status) {
        PmTaskStandard s = new PmTaskStandard();
        s.setId(standardId);
        s.setProjectId(projectId);
        s.setTaskId(taskId);
        s.setContent("lint 0 error");
        s.setStatus(status);
        s.setVersion(1L);
        return s;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<PmTaskStandard> chainMock(boolean updated) {
        UpdateChain<PmTaskStandard> chain = mock(UpdateChain.class);
        when(chain.set(any(QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    @Test
    void applyStatuses_updatesWithVersionCondition_andWritesEditActivity() {
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard(PmStatus.PENDING));
        UpdateChain<PmTaskStandard> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskStandard.class)).thenReturn(chain);
            service.applyStatuses(taskId, projectId,
                    List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 1L)), "s", "m");
        }
        verify(chain).set(PM_TASK_STANDARD.STATUS, PmStatus.PASSED);
        ArgumentCaptor<QueryCondition> whereCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        ArgumentCaptor<QueryCondition> andCaptor = ArgumentCaptor.forClass(QueryCondition.class);
        verify(chain, org.mockito.Mockito.times(2)).and(andCaptor.capture());
        java.util.List<Object> values = new java.util.ArrayList<>();
        values.add(whereCaptor.getValue().getValue());
        andCaptor.getAllValues().forEach(c -> values.add(c.getValue()));
        assertTrue(values.contains(standardId) && values.contains(1L) && values.contains(0),
                "条件更新带 id + version + deleted=0: " + values);
        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_EDIT), eq(null),
                metaCaptor.capture(), eq("s"), eq("m"));
        assertTrue(metaCaptor.getValue().contains("\"field\":\"standard:" + standardId + "\"")
                && metaCaptor.getValue().contains("\"from\":\"pending\"")
                && metaCaptor.getValue().contains("\"to\":\"passed\""), metaCaptor.getValue());
    }

    @Test
    void applyStatuses_zeroRows409_standardNotFound400_versionMissing400_sameStatusSkipped() {
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard(PmStatus.PENDING));
        UpdateChain<PmTaskStandard> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(PmTaskStandard.class)).thenReturn(chain);
            BusinessException ex409 = assertThrows(BusinessException.class, () -> service.applyStatuses(taskId,
                    projectId, List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.FAILED, 9L)), null, null));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex409.getCode());
            assertEquals("数据已被其他用户修改，请刷新后重试", ex409.getMessage());
        }
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());

        PmTaskStandard other = standard(PmStatus.PENDING);
        other.setTaskId(UUID.randomUUID());
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(other);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.applyStatuses(taskId,
                projectId, List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), null, null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex404.getCode());
        assertTrue(ex404.getMessage().contains("验收标准不存在"), ex404.getMessage());

        BusinessException exVer = assertThrows(BusinessException.class, () -> service.applyStatuses(taskId,
                projectId, List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, null)), null, null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exVer.getCode());

        // 状态未变化 → 幂等跳过（不更新、不记活动）
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard(PmStatus.PASSED));
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            service.applyStatuses(taskId, projectId,
                    List.of(new PmStandardStatusUpdateDto(standardId, PmStatus.PASSED, 0L)), null, null);
            updateChain.verify(() -> UpdateChain.of(PmTaskStandard.class), never());
        }
        verify(pmTaskActivityLog, never()).append(any(), any(), anyString(), any(), any(), any(), any());
    }

    @Test
    void listByTask_returnsStandardsWithCases_inOrder() {
        PmTaskStandard standard = standard(PmStatus.PENDING);
        when(pmTaskStandardMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(standard));
        PmTaskCase c = new PmTaskCase();
        c.setId(UUID.randomUUID());
        c.setProjectId(projectId);
        c.setStandardId(standardId);
        c.setContent("空密码返回401");
        c.setStatus(PmStatus.PENDING);
        when(pmTaskCaseMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(c));

        List<PmTaskStandardVO> list = service.listByTask(taskId);

        assertEquals(1, list.size());
        PmTaskStandardVO vo = list.get(0);
        assertEquals(standardId, vo.id());
        assertEquals(1, vo.cases().size());
        assertEquals("空密码返回401", vo.cases().get(0).content());
        assertEquals(standardId, vo.cases().get(0).standardId());
    }
}
