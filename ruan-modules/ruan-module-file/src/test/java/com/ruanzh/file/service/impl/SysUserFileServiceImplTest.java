package com.ruanzh.file.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFile;
import com.ruanzh.file.entity.dto.FileMoveDto;
import com.ruanzh.file.mapper.SysUserFileMapper;
import com.ruanzh.file.service.FileService;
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

/** {@link SysUserFileServiceImpl} 用户文件关联、归属校验与逻辑删除（deleted / delete_time 统一）。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysUserFileServiceImplTest {

    @Mock
    private FileService fileService;

    @Mock
    private SysUserFileMapper mapper;

    private SysUserFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysUserFileServiceImpl(fileService);
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysUserFile userFile(UUID userId) {
        SysUserFile uf = new SysUserFile();
        uf.setId(UUID.randomUUID());
        uf.setUserId(userId);
        uf.setFileId(UUID.randomUUID());
        uf.setFileName("old.txt");
        uf.setIsFavorite(false);
        return uf;
    }

    @Test
    void addUserFile_fallsBackToStoredFileNameAndIncrementsRef() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        SysFile sysFile = new SysFile();
        sysFile.setFileName("stored.txt");
        when(fileService.getFileInfo(fileId)).thenReturn(sysFile);

        SysUserFile result = service.addUserFile(userId, fileId, null, null);
        assertEquals(userId, result.getUserId());
        assertEquals(fileId, result.getFileId());
        assertEquals("stored.txt", result.getFileName());
        assertFalse(result.getIsFavorite());
        verify(fileService).incrementRef(fileId);

        when(fileService.getFileInfo(fileId)).thenReturn(sysFile);
        assertEquals("custom.txt", service.addUserFile(userId, fileId, null, "custom.txt").getFileName());
    }

    @Test
    void getOwnedUserFile_rejectsMissingAndForeignRecords() {
        UUID userId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        when(mapper.selectOneById(missingId)).thenReturn(null);
        assertEquals("文件记录不存在",
                assertThrows(BusinessException.class,
                        () -> service.getOwnedUserFile(missingId, userId)).getMessage());

        SysUserFile foreign = userFile(UUID.randomUUID());
        when(mapper.selectOneById(foreign.getId())).thenReturn(foreign);
        assertThrows(BusinessException.class, () -> service.getOwnedUserFile(foreign.getId(), userId));
    }

    @Test
    void getOwnedUserFile_treatsLogicallyDeletedRecordAsMissing() {
        // 已逻辑删除的行：MyBatis-Flex 的 selectOneById 自动带 deleted=0 → 返回 null → 按"文件记录不存在"拒绝
        UUID userId = UUID.randomUUID();
        UUID deletedId = UUID.randomUUID();
        when(mapper.selectOneById(deletedId)).thenReturn(null);
        assertEquals("文件记录不存在",
                assertThrows(BusinessException.class, () -> service.getOwnedUserFile(deletedId, userId)).getMessage());
    }

    @Test
    void moveAndRenameAndToggleFavorite_updateOwnedRecords() {
        UUID userId = UUID.randomUUID();
        SysUserFile uf = userFile(userId);
        when(mapper.selectOneById(uf.getId())).thenReturn(uf);

        UUID target = UUID.randomUUID();
        FileMoveDto dto = new FileMoveDto();
        dto.setFileIds(List.of(uf.getId()));
        dto.setTargetFolderId(target);
        service.move(dto, userId);
        assertEquals(target, uf.getFolderId());

        service.rename(uf.getId(), "  new.txt  ", userId);
        assertEquals("new.txt", uf.getFileName());

        service.toggleFavorite(uf.getId(), userId);
        assertTrue(uf.getIsFavorite());
        service.toggleFavorite(uf.getId(), userId);
        assertFalse(uf.getIsFavorite());
        verify(mapper, times(4)).update(uf);
    }

    @Test
    void removeUserFile_logicDeletesUserFileAndStillDeletesPhysicalFile() {
        UUID userId = UUID.randomUUID();
        SysUserFile uf = userFile(userId);
        when(mapper.selectOneById(uf.getId())).thenReturn(uf);

        service.removeUserFile(uf.getId(), userId);

        // 走 MyBatis-Flex 逻辑删（removeById → deleteById），不再 setDeletedAt + updateById
        verify(mapper).deleteById(uf.getId());
        verify(mapper, never()).update(any(SysUserFile.class));
        // 远端对象删除 + sys_file 物理删的副作用保留
        verify(fileService).deleteFile(uf.getFileId());
        // 实体不再有 deletedAt 字段（统一由 BaseEntity.deleted + deleteTime 承载）
        assertEquals(null, uf.getDeleted());
    }

    @Test
    void removeUserFile_throwsForForeignOrMissingUserFile() {
        UUID userId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        when(mapper.selectOneById(missingId)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.removeUserFile(missingId, userId));
        verify(mapper, never()).deleteById(any(UUID.class));
        verify(fileService, never()).deleteFile(any());

        SysUserFile foreign = userFile(UUID.randomUUID());
        when(mapper.selectOneById(foreign.getId())).thenReturn(foreign);
        assertThrows(BusinessException.class, () -> service.removeUserFile(foreign.getId(), userId));
        verify(mapper, never()).deleteById(foreign.getId());
    }

    @Test
    void batchRemoveUserFile_logicDeletesEachAndDeletesPhysicalFile() {
        UUID userId = UUID.randomUUID();
        SysUserFile first = userFile(userId);
        SysUserFile second = userFile(userId);
        when(mapper.selectOneById(first.getId())).thenReturn(first);
        when(mapper.selectOneById(second.getId())).thenReturn(second);

        service.batchRemoveUserFile(List.of(first.getId(), second.getId()), userId);

        verify(mapper).deleteById(first.getId());
        verify(mapper).deleteById(second.getId());
        verify(mapper, never()).update(any(SysUserFile.class));
        verify(fileService).deleteFile(first.getFileId());
        verify(fileService).deleteFile(second.getFileId());
    }

    @Test
    void pageByUser_doesNotUseLegacyDeletedAtFilter() {
        // 查询过滤 deleted=0 由 MyBatis-Flex 逻辑删除自动注入，不再手写 deleted_at is null
        UUID userId = UUID.randomUUID();
        Page<Object> emptyPage = new Page<>();
        emptyPage.setRecords(List.of());
        when(mapper.paginateAs(any(), any(QueryWrapper.class), any())).thenReturn(emptyPage);
        service.pageByUser(userId, 1, 10, null, null, null);

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).paginateAs(any(), captor.capture(), any());
        String sql = captor.getValue().toSQL();
        assertFalse(sql.contains("deleted_at"), "不应再出现 deleted_at 过滤: " + sql);
        assertTrue(sql.contains("user_id"), "应保留 user_id 业务条件: " + sql);
    }

    @Test
    void getUserFileByFileId_queriesWithoutLegacyDeletedAtCondition() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        assertNull(service.getUserFileByFileId(fileId, userId));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectOneByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertFalse(sql.contains("deleted_at"), "不应再出现 deleted_at 过滤: " + sql);
        assertTrue(sql.contains("file_id"), "应保留 file_id 业务条件: " + sql);
    }
}
