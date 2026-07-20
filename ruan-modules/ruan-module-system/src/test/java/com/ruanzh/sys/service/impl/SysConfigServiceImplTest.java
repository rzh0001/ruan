package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysConfigMapper;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysConfigServiceImpl - 配置服务")
class SysConfigServiceImplTest {

    @Mock
    private SysConfigMapper sysConfigMapper;

    private SysConfigServiceImpl sysConfigService;

    @BeforeEach
    void setUp() throws Exception {
        sysConfigService = new SysConfigServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysConfigService, sysConfigMapper);
    }

    @Test
    @DisplayName("getConfigsByModuleAndGroup - 只按模块查询")
    void testGetConfigsByModuleAndGroup_withModuleOnly_shouldQueryByModule() {
        SysConfig config = new SysConfig();
        config.setModule("system");
        config.setCode("site_name");
        config.setValue("MySite");
        when(sysConfigMapper.selectListByQuery(any())).thenReturn(Collections.singletonList(config));

        List<SysConfig> result = sysConfigService.getConfigsByModuleAndGroup("system", null);

        assertEquals(1, result.size());
        assertEquals("MySite", result.get(0).getValue());
    }

    @Test
    @DisplayName("getConfigsByModuleAndGroup - 按模块和分组查询")
    void testGetConfigsByModuleAndGroup_withModuleAndGroup_shouldQueryBoth() {
        SysConfig config = new SysConfig();
        config.setModule("system");
        config.setGroup("mail");
        config.setCode("smtp_host");
        config.setValue("smtp.example.com");
        when(sysConfigMapper.selectListByQuery(any())).thenReturn(Collections.singletonList(config));

        List<SysConfig> result = sysConfigService.getConfigsByModuleAndGroup("system", "mail");

        assertEquals(1, result.size());
        assertEquals("smtp_host", result.get(0).getCode());
    }

    @Test
    @DisplayName("getConfigsByModuleAndGroup - 空数据返回空列表")
    void testGetConfigsByModuleAndGroup_withNoData_shouldReturnEmpty() {
        when(sysConfigMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysConfig> result = sysConfigService.getConfigsByModuleAndGroup("nonexistent", null);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getConfigValue - 配置存在返回值")
    void testGetConfigValue_withExistingConfig_shouldReturnValue() {
        SysConfig config = new SysConfig();
        config.setCode("site_name");
        config.setValue("MySite");
        when(sysConfigMapper.selectOneByQuery(any())).thenReturn(config);

        String result = sysConfigService.getConfigValue("system", null, "site_name");

        assertEquals("MySite", result);
    }

    @Test
    @DisplayName("getConfigValue - 配置不存在返回 null")
    void testGetConfigValue_withNonExistentConfig_shouldReturnNull() {
        when(sysConfigMapper.selectOneByQuery(any())).thenReturn(null);

        String result = sysConfigService.getConfigValue("system", null, "nonexistent");

        assertNull(result);
    }

    @Test
    @DisplayName("getConfigValue - 配置不存在返回默认值")
    void testGetConfigValue_withNonExistentConfig_shouldReturnDefault() {
        when(sysConfigMapper.selectOneByQuery(any())).thenReturn(null);

        String result = sysConfigService.getConfigValue("system", null, "nonexistent", "default");

        assertEquals("default", result);
    }

    @Test
    @DisplayName("getConfigMapByModuleAndGroup - 返回 code->value 映射")
    void testGetConfigMapByModuleAndGroup_shouldReturnMap() {
        SysConfig c1 = new SysConfig();
        c1.setCode("site_name");
        c1.setValue("MySite");
        SysConfig c2 = new SysConfig();
        c2.setCode("site_desc");
        c2.setValue("Description");

        when(sysConfigMapper.selectListByQuery(any())).thenReturn(Arrays.asList(c1, c2));

        Map<String, String> result = sysConfigService.getConfigMapByModuleAndGroup("system", null);

        assertEquals(2, result.size());
        assertEquals("MySite", result.get("site_name"));
        assertEquals("Description", result.get("site_desc"));
    }

    @Test
    @DisplayName("getConfigMapByModuleAndGroup - 空数据返回空 Map")
    void testGetConfigMapByModuleAndGroup_withEmptyData_shouldReturnEmptyMap() {
        when(sysConfigMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        Map<String, String> result = sysConfigService.getConfigMapByModuleAndGroup("system", null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("saveOrUpdateConfig - 配置已存在则更新")
    void testSaveOrUpdateConfig_withExistingConfig_shouldUpdate() {
        SysConfig existing = new SysConfig();
        existing.setId(1L);
        existing.setCode("site_name");
        existing.setValue("OldValue");
        when(sysConfigMapper.selectOneByQuery(any())).thenReturn(existing);
        when(sysConfigMapper.update(any())).thenReturn(1);

        sysConfigService.saveOrUpdateConfig("system", null, "site_name", "NewValue", "备注");

        verify(sysConfigMapper).update(argThat(c ->
                "NewValue".equals(((SysConfig) c).getValue()) &&
                "备注".equals(((SysConfig) c).getRemark())));
        verify(sysConfigMapper, never()).insert(any());
    }

    @Test
    @DisplayName("saveOrUpdateConfig - 配置不存在则新增")
    void testSaveOrUpdateConfig_withNewConfig_shouldCreate() {
        when(sysConfigMapper.selectOneByQuery(any())).thenReturn(null);
        when(sysConfigMapper.insert(any())).thenReturn(1);

        sysConfigService.saveOrUpdateConfig("system", "mail", "smtp_host", "smtp.example.com", "邮件服务器");

        verify(sysConfigMapper).insert(argThat(c ->
                "smtp_host".equals(((SysConfig) c).getCode()) &&
                "smtp.example.com".equals(((SysConfig) c).getValue())));
        verify(sysConfigMapper, never()).update(any());
    }

    @Test
    @DisplayName("deleteConfigsByModuleAndGroup - 按模块删除")
    void testDeleteConfigsByModuleAndGroup_withModuleOnly_shouldDeleteByModule() {
        when(sysConfigMapper.deleteByQuery(any())).thenReturn(3);

        sysConfigService.deleteConfigsByModuleAndGroup("system", null);

        verify(sysConfigMapper).deleteByQuery(any());
    }

    @Test
    @DisplayName("deleteConfigsByModuleAndGroup - 按模块和分组删除")
    void testDeleteConfigsByModuleAndGroup_withGroup_shouldDeleteByModuleAndGroup() {
        when(sysConfigMapper.deleteByQuery(any())).thenReturn(1);

        sysConfigService.deleteConfigsByModuleAndGroup("system", "mail");

        verify(sysConfigMapper).deleteByQuery(any());
    }

    @Test
    @DisplayName("createCheck - 返回原实体")
    void testCreateCheck_shouldReturnEntity() {
        SysConfig entity = new SysConfig();
        entity.setModule("system");
        entity.setCode("test");

        SysConfig result = sysConfigService.createCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("updateCheck - 返回原实体")
    void testUpdateCheck_shouldReturnEntity() {
        SysConfig entity = new SysConfig();
        entity.setId(1L);
        entity.setCode("test");

        SysConfig result = sysConfigService.updateCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("deleteCheck - 实体存在返回实体")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysConfig entity = new SysConfig();
        entity.setId(1L);
        entity.setCode("test");
        when(sysConfigMapper.selectOneById(1L)).thenReturn(entity);

        SysConfig result = sysConfigService.deleteCheck(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    @DisplayName("deleteCheck - 实体不存在抛 BusinessException")
    void testDeleteCheck_withNonExistentEntity_shouldThrow() {
        when(sysConfigMapper.selectOneById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysConfigService.deleteCheck(99L));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }
}
