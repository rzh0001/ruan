package com.ruanzh.file.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.file.entity.SysFileFolder;
import com.ruanzh.file.mapper.SysFileFolderMapper;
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

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link SysFileFolderServiceImpl} 文件夹校验、归属校验与排序查询。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysFileFolderServiceImplTest {

    @Mock
    private SysFileFolderMapper mapper;

    private SysFileFolderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysFileFolderServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysFileFolder folder(UUID userId) {
        SysFileFolder folder = new SysFileFolder();
        folder.setId(UUID.randomUUID());
        folder.setUserId(userId);
        folder.setName("  资料  ");
        return folder;
    }

    @Test
    void createCheck_validatesNameAndAppliesDefaults() {
        SysFileFolder blank = folder(UUID.randomUUID());
        blank.setName("  ");
        assertEquals("文件夹名称不能为空",
                assertThrows(BusinessException.class, () -> service.createCheck(blank)).getMessage());

        SysFileFolder tooLong = folder(UUID.randomUUID());
        tooLong.setName("x".repeat(101));
        assertTrue(assertThrows(BusinessException.class, () -> service.createCheck(tooLong))
                .getMessage().contains("100"));

        SysFileFolder valid = folder(UUID.randomUUID());
        assertSame(valid, service.createCheck(valid));
        assertEquals(0, valid.getSortOrder());
    }

    @Test
    void deleteCheck_rejectsMissingFolder() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        assertTrue(assertThrows(BusinessException.class, () -> service.deleteCheck(id))
                .getMessage().contains("文件夹不存在"));
    }

    @Test
    void rename_trimsNameAndRejectsForeignFolder() {
        UUID userId = UUID.randomUUID();
        SysFileFolder owned = folder(userId);
        when(mapper.selectOneById(owned.getId())).thenReturn(owned);
        service.rename(owned.getId(), "  新名称  ", userId);
        assertEquals("新名称", owned.getName());
        verify(mapper).update(owned);

        SysFileFolder foreign = folder(UUID.randomUUID());
        when(mapper.selectOneById(foreign.getId())).thenReturn(foreign);
        assertEquals("文件夹不存在",
                assertThrows(BusinessException.class,
                        () -> service.rename(foreign.getId(), "x", userId)).getMessage());
    }

    @Test
    void listByUser_filtersByOwnerAndOrdersBySortOrder() {
        UUID userId = UUID.randomUUID();
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertTrue(service.listByUser(userId).isEmpty());

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("user_id") && sql.contains("sort_order"), sql);
    }
}
