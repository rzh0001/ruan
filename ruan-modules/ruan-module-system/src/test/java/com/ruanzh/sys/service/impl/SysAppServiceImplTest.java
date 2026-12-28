package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysAppMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link SysAppServiceImpl} 应用元数据 CRUD 业务校验：
 * app_code 唯一、base_path 合法且互不冲突、default_path 必须位于 base_path 下、删除应用前无菜单。
 */
@ExtendWith(MockitoExtension.class)
class SysAppServiceImplTest {

    @Mock
    private SysAppMapper sysAppMapper;

    @Mock
    private SysMenuMapper sysMenuMapper;

    private SysAppServiceImpl service;

    private final UUID adminId = UUID.fromString("018cc251-f500-7000-8000-000000000001");
    private final UUID pmId = UUID.fromString("018cc251-f500-7000-8000-000000000002");

    @BeforeEach
    void setUp() {
        service = new SysAppServiceImpl(sysMenuMapper);
        ReflectionTestUtils.setField(service, "mapper", sysAppMapper);
    }

    private SysApp app(UUID id, String code, String basePath, String defaultPath) {
        SysApp app = new SysApp();
        app.setId(id);
        app.setAppCode(code);
        app.setAppName(code);
        app.setBasePath(basePath);
        app.setDefaultPath(defaultPath);
        app.setSortOrder(10);
        app.setStatus(1);
        return app;
    }

    private void noCodeConflict() {
        when(sysAppMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
    }

    private void noPathConflict() {
        when(sysAppMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                app(adminId, "ruan-admin", "/", "/dashboard")));
    }

    @Test
    void createRejectsBlankFieldsAndInvalidPaths() {
        assertThrows(BusinessException.class, () -> service.createCheck(null));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "  ", "/pm", "/pm")));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "pm", "pm", "/pm")));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "pm", "/pm/", "/pm")));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "pm", "/pm//x", "/pm/x")));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "pm", "/pm?x=1", "/pm")));
        assertThrows(BusinessException.class, () -> service.createCheck(app(null, "pm", "/pm", "/pmx")));
    }

    @Test
    void createDefaultsPathMustBeUnderBasePath() {
        noCodeConflict();
        noPathConflict();
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.createCheck(app(null, "pm2", "/pm2", "/pm/task")));
        assertTrue(error.getMessage().contains("默认落地页必须位于路径前缀下"), error.getMessage());

        SysApp ok = app(null, "pm2", "/pm2", "/pm2/task");
        assertDoesNotThrow(() -> service.createCheck(ok));
        assertEquals("/pm2", ok.getBasePath());
    }

    @Test
    void createRejectsDuplicateAppCodeWithConflict() {
        when(sysAppMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.createCheck(app(null, "ruan-admin", "/admin", "/admin")));
        assertEquals(409, error.getCode());
        assertTrue(error.getMessage().contains("应用编码已存在"));
    }

    @Test
    void createRejectsOverlappingBasePathButAllowsSiblingPrefix() {
        noCodeConflict();
        when(sysAppMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                app(adminId, "ruan-admin", "/", "/dashboard"),
                app(pmId, "pm-workspace", "/pm", "/pm/project")));

        BusinessException overlap = assertThrows(BusinessException.class,
                () -> service.createCheck(app(null, "pm-sub", "/pm/sub", "/pm/sub")));
        assertEquals(409, overlap.getCode());
        assertTrue(overlap.getMessage().contains("路径前缀与已有应用冲突"));

        assertDoesNotThrow(() -> service.createCheck(app(null, "pmx", "/pmx", "/pmx")));
    }

    @Test
    void updateValidatesExistenceAndExcludesSelfFromUniqueness() {
        UUID id = UUID.randomUUID();
        when(sysAppMapper.selectOneById(id)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.updateCheck(app(id, "pm", "/pm", "/pm")));

        SysApp existing = app(id, "pm", "/pm", "/pm/project");
        when(sysAppMapper.selectOneById(id)).thenReturn(existing);
        when(sysAppMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        when(sysAppMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(existing));

        SysApp update = app(id, "pm", "/pm", "/pm/task");
        assertDoesNotThrow(() -> service.updateCheck(update));
        assertEquals("/pm/task", update.getDefaultPath());
    }

    @Test
    void deleteRejectsAppWithMenusAndAllowsEmptyApp() {
        SysApp app = app(pmId, "pm-workspace", "/pm", "/pm/project");
        when(sysAppMapper.selectOneById(pmId)).thenReturn(app);
        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(4L);

        BusinessException error = assertThrows(BusinessException.class, () -> service.deleteCheck(pmId));
        assertTrue(error.getMessage().contains("应用下存在菜单"), error.getMessage());

        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertNotNull(service.deleteCheck(pmId));
    }

    @Test
    void batchDeleteRejectsWhenAnyAppHasMenus() {
        SysApp first = app(adminId, "ruan-admin", "/", "/dashboard");
        SysApp second = app(pmId, "pm-workspace", "/pm", "/pm/project");
        when(sysAppMapper.selectListByIds(List.of(adminId, pmId))).thenReturn(List.of(first, second));
        when(sysMenuMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(4L);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.batchDeleteCheck(List.of(adminId, pmId)));
        assertTrue(error.getMessage().contains("应用下存在菜单"), error.getMessage());
    }
}
