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
import com.ruanzh.util.PasswordUtil;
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
    void createCheck_hashesSharePasswordWithBcryptAndClearsBlank() {
        UUID userId = UUID.randomUUID();
        try (MockedStatic<SaTokenUtils> saTokenUtils = mockStatic(SaTokenUtils.class)) {
            saTokenUtils.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(userId);

            SysUserFileShare entity = share(userId);
            entity.setShareType(2);
            entity.setPassword("share-secret");
            when(userFileService.getUserFileByFileId(entity.getFileId(), userId)).thenReturn(new SysUserFile());
            service.createCheck(entity);
            assertNotEquals("share-secret", entity.getPassword(), "分享密码不得明文入库");
            assertTrue(PasswordUtil.isBcryptHash(entity.getPassword()));
            assertTrue(PasswordUtil.verifyPassword("share-secret", entity.getPassword()));

            SysUserFileShare blank = share(userId);
            blank.setShareType(1);
            blank.setPassword("   ");
            when(userFileService.getUserFileByFileId(blank.getFileId(), userId)).thenReturn(new SysUserFile());
            service.createCheck(blank);
            assertNull(blank.getPassword(), "空白密码不存库");

            SysUserFileShare publicShare = share(userId);
            publicShare.setShareType(1);
            publicShare.setPassword(null);
            when(userFileService.getUserFileByFileId(publicShare.getFileId(), userId)).thenReturn(new SysUserFile());
            service.createCheck(publicShare);
            assertNull(publicShare.getPassword());
        }
    }

    @Test
    void upgradeLegacyPasswordHash_updatesPasswordColumnOnly() {
        UUID shareId = UUID.randomUUID();
        String hashed = PasswordUtil.encryptPassword("legacy-secret");
        @SuppressWarnings("unchecked")
        com.mybatisflex.core.update.UpdateChain<SysUserFileShare> chain =
                mock(com.mybatisflex.core.update.UpdateChain.class);
        @SuppressWarnings("unchecked")
        com.mybatisflex.core.query.QueryConditionBuilder<com.mybatisflex.core.update.UpdateChain<SysUserFileShare>> builder =
                mock(com.mybatisflex.core.query.QueryConditionBuilder.class);
        when(chain.set(any(com.mybatisflex.core.util.LambdaGetter.class), any())).thenReturn(chain);
        when(chain.where(any(com.mybatisflex.core.util.LambdaGetter.class))).thenReturn(builder);
        when(builder.eq(org.mockito.ArgumentMatchers.any(Object.class))).thenReturn(chain);
        when(chain.update()).thenReturn(true);

        try (MockedStatic<com.mybatisflex.core.update.UpdateChain> updateChain =
                     mockStatic(com.mybatisflex.core.update.UpdateChain.class)) {
            updateChain.when(() -> com.mybatisflex.core.update.UpdateChain.of(SysUserFileShare.class))
                    .thenReturn(chain);
            service.upgradeLegacyPasswordHash(shareId, hashed);
        }

        verify(chain).set(any(com.mybatisflex.core.util.LambdaGetter.class), eq(hashed));
        verify(builder).eq(shareId);
        verify(chain).update();
        verify(mapper, never()).update(any(SysUserFileShare.class));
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

    @SuppressWarnings("unchecked")
    private com.mybatisflex.core.update.UpdateChain<SysUserFileShare> mockConsumeDownloadChain(boolean updated) {
        com.mybatisflex.core.update.UpdateChain<SysUserFileShare> chain =
                mock(com.mybatisflex.core.update.UpdateChain.class);
        com.mybatisflex.core.query.QueryCondition condition = mock(com.mybatisflex.core.query.QueryCondition.class);
        // 链式调用自引用：setRaw -> chain；where(QueryCondition) -> chain；
        // SYS_USER_FILE_SHARE.DOWNLOAD_LIMIT.eq(0).or(...) 的 or 返回组合 QueryCondition（真实对象，非 mock）；
        // chain.and(QueryCondition) -> chain
        when(chain.setRaw(any(com.mybatisflex.core.util.LambdaGetter.class), any())).thenReturn(chain);
        when(chain.where(any(com.mybatisflex.core.query.QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(com.mybatisflex.core.query.QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    @Test
    void consumeDownload_conditionalAtomicUpdate_incrementsOnlyDownloadCountAndVersion() {
        SysUserFileShare share = share(UUID.randomUUID());
        share.setDownloadLimit(5);
        share.setDownloadCount(2);
        org.mockito.MockedStatic<com.mybatisflex.core.update.UpdateChain> updateChain =
                mockStatic(com.mybatisflex.core.update.UpdateChain.class);
        com.mybatisflex.core.update.UpdateChain<SysUserFileShare> chain = mockConsumeDownloadChain(true);
        try (updateChain) {
            updateChain.when(() -> com.mybatisflex.core.update.UpdateChain.of(SysUserFileShare.class))
                    .thenReturn(chain);
            service.consumeDownload(share);
        }

        // 只更新 download_count 与 version 两行自增表达式，绝不整实体 updateById 回写
        verify(chain, times(2)).setRaw(any(com.mybatisflex.core.util.LambdaGetter.class), any());
        verify(chain).update();
        verify(mapper, never()).update(any(SysUserFileShare.class));
        verify(mapper, never()).update(any(SysUserFileShare.class), anyBoolean());
        assertEquals(3, share.getDownloadCount());
    }

    @Test
    void consumeDownload_zeroRowsAffected_throwsLimitOrInvalidShare() {
        SysUserFileShare share = share(UUID.randomUUID());
        com.mybatisflex.core.update.UpdateChain<SysUserFileShare> chain = mockConsumeDownloadChain(false);
        try (org.mockito.MockedStatic<com.mybatisflex.core.update.UpdateChain> updateChain =
                     mockStatic(com.mybatisflex.core.update.UpdateChain.class)) {
            updateChain.when(() -> com.mybatisflex.core.update.UpdateChain.of(SysUserFileShare.class))
                    .thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.consumeDownload(share));
            assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
            assertTrue(ex.getMessage().contains("下载次数已达上限") && ex.getMessage().contains("分享已失效"), ex.getMessage());
        }
        verify(mapper, never()).update(any(SysUserFileShare.class));
    }

    @Test
    void consumeDownload_nullShareOrId_rejectedWithoutUpdate() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.consumeDownload(null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());

        SysUserFileShare noId = share(UUID.randomUUID());
        noId.setId(null);
        BusinessException ex2 = assertThrows(BusinessException.class, () -> service.consumeDownload(noId));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex2.getCode());
    }

    @Test
    void consumeDownload_buildsConditionalUpdateSqlWithBusinessPreconditions() {
        // 直接校验生成的 SQL：带 status=1 前提 + (download_limit=0 OR download_count<download_limit)，
        // 并发下已撤销/已达上限的分享 update 影响 0 行而失败，不会复活已撤销分享。
        SysUserFileShare share = share(UUID.randomUUID());
        com.mybatisflex.core.update.UpdateChain<SysUserFileShare> chain = mockConsumeDownloadChain(true);
        try (org.mockito.MockedStatic<com.mybatisflex.core.update.UpdateChain> updateChain =
                     mockStatic(com.mybatisflex.core.update.UpdateChain.class)) {
            updateChain.when(() -> com.mybatisflex.core.update.UpdateChain.of(SysUserFileShare.class))
                    .thenReturn(chain);
            service.consumeDownload(share);
        }
        // 断言条件链：where(id=?) 与 and(status=1)、and(download_limit=0 OR download_count<download_limit)
        org.mockito.ArgumentCaptor<com.mybatisflex.core.query.QueryCondition> whereCaptor =
                org.mockito.ArgumentCaptor.forClass(com.mybatisflex.core.query.QueryCondition.class);
        verify(chain).where(whereCaptor.capture());
        String whereSql = whereCaptor.getValue().toSql(List.of(), com.mybatisflex.core.dialect.DialectFactory.getDialect());
        assertTrue(whereSql.toLowerCase().contains("id") && whereSql.contains("?"), whereSql);
        org.mockito.ArgumentCaptor<com.mybatisflex.core.query.QueryCondition> andCaptor =
                org.mockito.ArgumentCaptor.forClass(com.mybatisflex.core.query.QueryCondition.class);
        verify(chain, times(2)).and(andCaptor.capture());
        String andSql = andCaptor.getAllValues().stream()
                .map(c -> c.toSql(List.of(), com.mybatisflex.core.dialect.DialectFactory.getDialect()))
                .reduce("", (a, b) -> a + " AND " + b);
        assertTrue(andSql.contains("`status` = ?"), andSql);
        assertTrue(andSql.contains("`download_limit` = ? OR `download_count` < `download_limit`"), andSql);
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
    void deleteEntity_revokesShareByStatusZeroAndDoesNotTouchDeletedColumn() {
        // B 决策：sys_user_file_share 的 status=0 撤销语义保留不动（撤销≠逻辑删除）
        UUID userId = UUID.randomUUID();
        SysUserFileShare share = share(userId);
        try (MockedStatic<SaTokenUtils> saTokenUtils = mockStatic(SaTokenUtils.class)) {
            saTokenUtils.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(userId);
            when(mapper.selectOneById(share.getId())).thenReturn(share);
            when(userFileService.getOwnedUserFile(share.getUserFileId(), userId)).thenReturn(new SysUserFile());

            assertTrue(service.deleteEntity(share.getId()));
        }
        assertEquals(0, share.getStatus(), "撤销必须写 status=0");
        assertNull(share.getDeleted(), "撤销不写 deleted 列");
        verify(mapper).update(share);
        verify(mapper, never()).deleteById(any());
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
