package com.ruanzh.file.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.entity.dto.ShareQueryDto;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.mapper.SysUserFileShareMapper;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link SysUserFileShareServiceImpl} 分享校验、归属、限额与查询。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysUserFileShareServiceImplTest {

    @Mock
    private SysUserFileServiceImpl userFileService;

    @Mock
    private SysFileMapper sysFileMapper;

    @Mock
    private SysUserFileShareMapper mapper;

    private SysUserFileShareServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysUserFileShareServiceImpl(userFileService, sysFileMapper);
        ReflectionTestUtils.setField(service, "mapper", mapper);
        when(mapper.update(any(SysUserFileShare.class))).thenReturn(1);
    }

    private SysUserFileShare share(UUID userId) {
        SysUserFileShare share = new SysUserFileShare();
        share.setId(UUID.randomUUID());
        share.setCreatedBy(userId);
        share.setUserFileId(UUID.randomUUID());
        share.setFileId(UUID.randomUUID());
        share.setShareCode("0123456789abcdef");
        share.setStatus(1);
        share.setDownloadLimit(2);
        share.setDownloadCount(0);
        return share;
    }

    @Test
    void createCheck_rejectsMissingFileAndInitializesShare() {
        UUID userId = UUID.randomUUID();
        try (MockedStatic<SaTokenUtils> saTokenUtils = mockStatic(SaTokenUtils.class)) {
            saTokenUtils.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(userId);
            SysUserFileShare missing = share(userId);
            when(userFileService.getUserFileByFileId(missing.getFileId(), userId)).thenReturn(null);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.createCheck(missing));
            assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());

            SysUserFileShare entity = share(userId);
            entity.setShareCode(null);
            entity.setDownloadCount(999);
            entity.setStatus(null);
            SysUserFile userFile = new SysUserFile();
            userFile.setId(UUID.randomUUID());
            when(userFileService.getUserFileByFileId(entity.getFileId(), userId)).thenReturn(userFile);

            assertSame(entity, service.createCheck(entity));
            assertEquals(userFile.getId(), entity.getUserFileId());
            assertEquals(16, entity.getShareCode().length());
            assertEquals(0, entity.getDownloadCount());
            assertEquals(1, entity.getStatus());
        }
    }

    @Test
    void deleteCheck_requiresOwnerAndExistingShare() {
        UUID userId = UUID.randomUUID();
        try (MockedStatic<SaTokenUtils> saTokenUtils = mockStatic(SaTokenUtils.class)) {
            saTokenUtils.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(userId);
            UUID missingId = UUID.randomUUID();
            when(mapper.selectOneById(missingId)).thenReturn(null);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteCheck(missingId));
            assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());

            SysUserFileShare share = share(userId);
            when(mapper.selectOneById(share.getId())).thenReturn(share);
            when(userFileService.getOwnedUserFile(share.getUserFileId(), userId)).thenReturn(new SysUserFile());
            assertSame(share, service.deleteCheck(share.getId()));
        }
    }

    @Test
    void consumeDownload_enforcesLimitAndIncrementsCount() {
        SysUserFileShare share = share(UUID.randomUUID());
        share.setDownloadLimit(1);
        share.setDownloadCount(1);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.consumeDownload(share));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("下载次数已达上限"));

        share.setDownloadCount(0);
        service.consumeDownload(share);
        assertEquals(1, share.getDownloadCount());
        verify(mapper).update(share);

        share.setDownloadLimit(0);
        service.consumeDownload(share);
        assertEquals(2, share.getDownloadCount());
    }

    @Test
    void getByShareCode_queriesActiveShares() {
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        assertNull(service.getByShareCode("not-exist"));
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectOneByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("share_code") && sql.contains("status"), sql);
    }

    @Test
    void getSharedUserFileIds_shortCircuitsEmptyAndFiltersActive() {
        assertTrue(service.getSharedUserFileIds(List.of()).isEmpty());
        verify(mapper, never()).selectListByQuery(any(QueryWrapper.class));

        UUID id = UUID.randomUUID();
        SysUserFileShare share = share(UUID.randomUUID());
        share.setUserFileId(id);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(share));
        assertEquals(1, service.getSharedUserFileIds(List.of(id)).size());
        verify(mapper).selectListByQuery(any(QueryWrapper.class));
    }
}
