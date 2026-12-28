package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.service.SysAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SysAppBizService} 应用列表：返回全部启用且未删除的应用，不做权限过滤。
 */
@ExtendWith(MockitoExtension.class)
class SysAppBizServiceTest {

    @Mock
    private SysAppService sysAppService;

    private SysAppBizService service;

    @BeforeEach
    void setUp() {
        service = new SysAppBizService(sysAppService);
    }

    private SysApp app(UUID id, String code, int sort) {
        SysApp app = new SysApp();
        app.setId(id);
        app.setAppCode(code);
        app.setAppName(code);
        app.setBasePath("/" + code);
        app.setDefaultPath("/" + code);
        app.setSortOrder(sort);
        app.setStatus(1);
        return app;
    }

    @Test
    void listAllEnabledAppsReturnsAllAppsFromEnabledQueryOrderedBySort() {
        SysApp adminApp = app(UUID.fromString("018cc251-f500-7000-8000-000000000001"), "ruan-admin", 10);
        SysApp pmApp = app(UUID.fromString("018cc251-f500-7000-8000-000000000002"), "pm-workspace", 20);
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(List.of(adminApp, pmApp));

        List<SysApp> result = service.listAllEnabledApps();

        assertEquals(List.of(adminApp, pmApp), result);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysAppService).list(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("status"), sql);
        assertTrue(sql.contains("deleted"), sql);
        assertTrue(sql.contains("sort_order"), sql);
    }

    @Test
    void listAllEnabledAppsReturnsEmptyWhenNoEnabledApps() {
        when(sysAppService.list(any(QueryWrapper.class))).thenReturn(null);

        assertTrue(service.listAllEnabledApps().isEmpty());
    }
}
