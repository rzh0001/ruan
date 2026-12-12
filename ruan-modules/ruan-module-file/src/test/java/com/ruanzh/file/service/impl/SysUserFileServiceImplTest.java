package com.ruanzh.file.service.impl;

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

/** {@link SysUserFileServiceImpl} 用户文件关联、归属校验与软删除。 */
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
    void batchSoftDelete_marksDeletedAndDeletesPhysicalFile() {
        UUID userId = UUID.randomUUID();
        SysUserFile first = userFile(userId);
        SysUserFile second = userFile(userId);
        when(mapper.selectOneById(first.getId())).thenReturn(first);
        when(mapper.selectOneById(second.getId())).thenReturn(second);

        service.batchSoftDelete(List.of(first.getId(), second.getId()), userId);
        assertNotNull(first.getDeletedAt());
        assertNotNull(second.getDeletedAt());
        verify(fileService).deleteFile(first.getFileId());
        verify(fileService).deleteFile(second.getFileId());
    }

    @Test
    void getUserFileByFileId_queriesNonDeletedRecords() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        assertNull(service.getUserFileByFileId(fileId, userId));
        verify(mapper).selectOneByQuery(any(QueryWrapper.class));
    }
}
