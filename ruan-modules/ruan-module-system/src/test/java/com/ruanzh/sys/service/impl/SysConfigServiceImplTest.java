package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysConfigMapper;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link SysConfigServiceImpl} 配置键唯一性校验、默认值、批量读写与缓存清理。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysConfigServiceImplTest {

    @Mock
    private SysConfigMapper mapper;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache cache;

    private SysConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysConfigServiceImpl(cacheManager);
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysConfig config(UUID id, String key, String value) {
        SysConfig config = new SysConfig();
        config.setId(id);
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setConfigName("name-" + key);
        config.setRemark("remark");
        return config;
    }

    @Test
    void createCheck_validatesKeyPresenceAndUniqueness() {
        BusinessException blank = assertThrows(BusinessException.class,
                () -> service.createCheck(config(UUID.randomUUID(), "  ", "v")));
        assertEquals(ErrorCode.DATA_INVALID.getCode(), blank.getCode());
        assertEquals("参数键名不能为空", blank.getMessage());

        when(mapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(config(UUID.randomUUID(), "key", "v"));
        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> service.createCheck(config(UUID.randomUUID(), "key", "v2")));
        assertEquals(ErrorCode.DATA_EXISTS.getCode(), duplicate.getCode());
        assertEquals("参数键名已存在: key", duplicate.getMessage());

        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        SysConfig entity = config(UUID.randomUUID(), "new.key", "v");
        assertSame(entity, service.createCheck(entity));
    }

    @Test
    void updateCheck_validatesExistenceAndDuplicateExcludingSelf() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        BusinessException missing = assertThrows(BusinessException.class,
                () -> service.updateCheck(config(id, "key", "v")));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), missing.getCode());

        when(mapper.selectOneById(id)).thenReturn(config(id, "old.key", "old"));
        BusinessException blank = assertThrows(BusinessException.class,
                () -> service.updateCheck(config(id, "", "v")));
        assertEquals(ErrorCode.DATA_INVALID.getCode(), blank.getCode());

        when(mapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(config(UUID.randomUUID(), "other.key", "v"));
        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> service.updateCheck(config(id, "other.key", "v")));
        assertEquals("参数键名已存在: other.key", duplicate.getMessage());

        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(config(id, "key", "v"));
        SysConfig update = config(id, "key", "v2");
        assertSame(update, service.updateCheck(update));
    }

    @Test
    void deleteCheck_validatesExistence() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteCheck(id));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());

        SysConfig found = config(id, "key", "v");
        when(mapper.selectOneById(id)).thenReturn(found);
        assertSame(found, service.deleteCheck(id));
    }

    @Test
    void getConfigValue_returnsStoredValueOrFallback() {
        when(mapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(config(UUID.randomUUID(), "key", "stored"));
        assertEquals("stored", service.getConfigValue("key"));
        assertEquals("stored", service.getConfigValue("key", "fallback"));

        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        assertNull(service.getConfigValue("missing"));
        assertEquals("fallback", service.getConfigValue("missing", "fallback"));
    }

    @Test
    void getConfigValue_runsQueryUnderInternalContext() {
        // 回归：用户未登录（如注册页读密码策略、登录限流、激活流程）时，
        // sys_config 查询会被数据权限方言注入 1=0 而静默读空 → 回落默认值。
        // getConfigValue 必须以内部查询身份执行，让公开配置读取到真实库值。
        java.util.concurrent.atomic.AtomicBoolean internal = new java.util.concurrent.atomic.AtomicBoolean();
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            internal.set(com.ruanzh.context.SystemContext.isInternalQuery());
            return config(UUID.randomUUID(), "security.register.enabled", "false");
        });

        assertEquals("false", service.getConfigValue("security.register.enabled", "true"));
        assertTrue(internal.get(), "sys_config 配置读取必须显式声明内部查询身份，不能受匿名 1=0 影响");
        assertFalse(com.ruanzh.context.SystemContext.isInternalQuery(), "读取结束后内部标记必须恢复");
    }

    @Test
    void getConfigMap_collectsKeyValuePairs() {
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                config(UUID.randomUUID(), "a", "1"),
                config(UUID.randomUUID(), "b", "2")));
        Map<String, String> map = service.getConfigMap();
        assertEquals(2, map.size());
        assertEquals("1", map.get("a"));
        assertEquals("2", map.get("b"));
    }

    @Test
    void saveOrUpdateConfig_updatesExistingAndClearsCache() {
        when(cacheManager.getCache("sys:config")).thenReturn(cache);
        UUID id = UUID.randomUUID();
        SysConfig existing = config(id, "key", "old");
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);

        service.saveOrUpdateConfig("changed", "key", "new", "remark2");
        verify(mapper).update(existing);
        assertEquals("changed", existing.getConfigName());
        assertEquals("new", existing.getConfigValue());
        assertEquals("remark2", existing.getRemark());
        verify(cache).clear();
    }

    @Test
    void saveOrUpdateConfig_insertsNewAndClearsCache() {
        when(cacheManager.getCache("sys:config")).thenReturn(cache);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);

        service.saveOrUpdateConfig("name", "new.key", "value", "remark");
        verify(mapper).insert(any(SysConfig.class));
        verify(cache).clear();
    }

    @Test
    void clearCache_handlesNullCache() {
        when(cacheManager.getCache("sys:config")).thenReturn(cache);
        service.clearCache();
        verify(cache).clear();

        when(cacheManager.getCache("sys:config")).thenReturn(null);
        assertDoesNotThrow(() -> service.clearCache());
    }
}
