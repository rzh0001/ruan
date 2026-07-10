package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * SysDeptController 单元测试
 * <p>
 * 验证 Controller 层方法正确委托 Service
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDeptController - 部门控制器")
class SysDeptControllerTest {

    @Mock
    private SysDeptService sysDeptService;

    @InjectMocks
    private SysDeptController sysDeptController;

    @Test
    @DisplayName("export - 应调用 exportData 并返回成功结果")
    void testExport_shouldCallService() {
        when(sysDeptService.exportData(any())).thenReturn(Collections.emptyList());

        Result<List<SysDept>> result = sysDeptController.export(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0,
                "export 应返回成功响应");
        assertNotNull(result.getData());
        verify(sysDeptService).exportData(any());
    }

    @Test
    @DisplayName("count - 应调用 countWithQuery 并返回统计数字")
    void testCount_shouldCallService() {
        when(sysDeptService.countWithQuery(any())).thenReturn(42L);

        Result<Long> result = sysDeptController.count(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
        verify(sysDeptService).countWithQuery(any());
    }

    @Test
    @DisplayName("getTree - 应调用 service.getTree 并返回成功结果")
    void testGetTree_shouldCallService() {
        when(sysDeptService.getTree()).thenReturn(Collections.emptyList());

        Result<List<SysDeptTreeVO>> result = sysDeptController.getTree();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysDeptService).getTree();
    }
}

