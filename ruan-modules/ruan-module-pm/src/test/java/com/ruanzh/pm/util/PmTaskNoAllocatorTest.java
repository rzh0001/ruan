package com.ruanzh.pm.util;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskNoAllocator} 单测：只原子自增 {@code pm_project.num_seq}（1 条 UpdateChain setRaw 自增表达式，
 * 不递增 version）后读新值；项目不可见/0 行影响 → 404；参数空 → 400；任务 key 拼接。
 */
@ExtendWith(MockitoExtension.class)
class PmTaskNoAllocatorTest {

    @Mock
    private PmProjectMapper pmProjectMapper;

    @SuppressWarnings("unchecked")
    private UpdateChain<PmProject> chainMock(boolean updated) {
        UpdateChain<PmProject> chain = org.mockito.Mockito.mock(UpdateChain.class);
        when(chain.setRaw(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    @Test
    void allocate_incrementsNumSeqAtomically_andReturnsNewValue() {
        UUID projectId = UUID.randomUUID();
        PmProject project = new PmProject();
        project.setId(projectId);
        project.setNumSeq(7);
        UpdateChain<PmProject> chain = chainMock(true);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(pmProjectMapper)).thenReturn(chain);
            when(pmProjectMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(project);
            PmTaskNoAllocator allocator = new PmTaskNoAllocator(pmProjectMapper);
            assertEquals(7, allocator.allocate(projectId), "返回自增后的 num_seq");
        }
        // 只自增 num_seq（1 条 setRaw），不递增 pm_project.version（PRD §8.3.3(5)：避免高频建任务触发并发 409）
        verify(chain, org.mockito.Mockito.times(1)).setRaw(any(com.mybatisflex.core.query.QueryColumn.class), any());
        verify(chain).update();
    }

    @Test
    void allocate_zeroRowsAffected_throws404() {
        UUID projectId = UUID.randomUUID();
        UpdateChain<PmProject> chain = chainMock(false);
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(pmProjectMapper)).thenReturn(chain);
            PmTaskNoAllocator allocator = new PmTaskNoAllocator(pmProjectMapper);
            BusinessException ex = assertThrows(BusinessException.class, () -> allocator.allocate(projectId));
            assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode(), "项目不可见/已删 → 404");
        }
        verify(pmProjectMapper, never()).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void allocate_nullProjectId_400() {
        PmTaskNoAllocator allocator = new PmTaskNoAllocator(pmProjectMapper);
        BusinessException ex = assertThrows(BusinessException.class, () -> allocator.allocate(null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
    }

    @Test
    void taskKey_isProjectKeyDashNum() {
        assertEquals("PROJ-123", PmTaskNoAllocator.taskKey("PROJ", 123));
    }
}
