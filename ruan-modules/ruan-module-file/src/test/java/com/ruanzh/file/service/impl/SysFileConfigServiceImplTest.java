package com.ruanzh.file.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.mapper.SysFileConfigMapper;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link SysFileConfigServiceImpl} 默认配置互斥、删除校验与启用配置查询。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysFileConfigServiceImplTest {

    @Mock
    private SysFileConfigMapper mapper;

    private SysFileConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysFileConfigServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysFileConfig config(boolean isDefault, int status) {
        SysFileConfig config = new SysFileConfig();
        config.setId(UUID.randomUUID());
        config.setConfigName("local");
        config.setStorageType("local");
        config.setIsDefault(isDefault);
        config.setStatus(status);
        return config;
    }

    @Test
    void createCheck_setsDefaultAndClearsPreviousDefault() {
        SysFileConfig previous = config(true, 1);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(previous);

        SysFileConfig entity = config(true, 1);
        assertSame(entity, service.createCheck(entity));
        assertFalse(previous.getIsDefault(), "旧默认配置应被取消");
        verify(mapper).update(previous);
    }

    @Test
    void createCheck_nonDefaultDoesNotTouchExistingDefault() {
        SysFileConfig entity = config(false, 1);
        assertSame(entity, service.createCheck(entity));
        verify(mapper, never()).selectOneByQuery(any(QueryWrapper.class));
    }

    @Test
    void updateCheck_currentDefaultSkipsClearingItself() {
        UUID id = UUID.randomUUID();
        SysFileConfig currentDefault = config(true, 1);
        currentDefault.setId(id);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(currentDefault);

        SysFileConfig entity = config(true, 1);
        entity.setId(id);
        assertSame(entity, service.updateCheck(entity));
        assertTrue(currentDefault.getIsDefault(), "更新的就是当前默认配置时不应清掉自己");
        verify(mapper, never()).update(any(SysFileConfig.class));
    }

    @Test
    void updateCheck_otherBecomesDefaultClearsPreviousDefault() {
        SysFileConfig previous = config(true, 1);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(previous);

        SysFileConfig entity = config(true, 1);
        entity.setId(UUID.randomUUID());
        assertSame(entity, service.updateCheck(entity));
        assertFalse(previous.getIsDefault(), "其他配置转为默认时应清掉旧默认");
        verify(mapper).update(previous);
    }

    @Test
    void createAndUpdateEntity_areTransactional() throws Exception {
        assertTrue(SysFileConfigServiceImpl.class.getMethod("createEntity", SysFileConfig.class)
                .isAnnotationPresent(Transactional.class));
        assertTrue(SysFileConfigServiceImpl.class.getMethod("updateEntity", SysFileConfig.class)
                .isAnnotationPresent(Transactional.class));
    }

    @Test
    void deleteCheck_rejectsMissingAndDefaultConfig() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        assertTrue(assertThrows(BusinessException.class, () -> service.deleteCheck(id))
                .getMessage().contains("配置不存在"));

        when(mapper.selectOneById(id)).thenReturn(config(true, 1));
        assertEquals("默认配置不能删除",
                assertThrows(BusinessException.class, () -> service.deleteCheck(id)).getMessage());
    }

    @Test
    void deleteCheck_returnsEntityForNormalConfig() {
        SysFileConfig entity = config(false, 1);
        when(mapper.selectOneById(entity.getId())).thenReturn(entity);
        assertSame(entity, service.deleteCheck(entity.getId()));
    }

    @Test
    void listEnabled_queriesEnabledConfigsOrderedByDefaultAndName() {
        SysFileConfig enabled = config(true, 1);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(enabled));

        List<SysFileConfig> result = service.listEnabled();
        assertEquals(List.of(enabled), result);

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("status"), sql);
        assertTrue(sql.contains("order by") && sql.contains("desc") && sql.contains("asc"), sql);
        assertTrue(sql.contains("is_default") && sql.contains("config_name"), sql);
    }
}
