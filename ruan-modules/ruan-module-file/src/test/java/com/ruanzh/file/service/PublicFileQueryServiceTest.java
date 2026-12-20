package com.ruanzh.file.service;

import com.ruanzh.context.SystemContext;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.service.impl.SysUserFileShareServiceImpl;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 公开文件查询回归：授权校验仍生效，且取数过程带显式内部查询标记（不被 1=0 误伤）。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PublicFileQueryServiceTest {

    @Mock
    private FileService fileService;
    @Mock
    private SysUserFileShareServiceImpl shareService;

    private PublicFileQueryService service;
    private UUID fileId;

    @BeforeEach
    void setUp() {
        service = new PublicFileQueryService(fileService, shareService);
        fileId = UUID.randomUUID();
        SystemContext.clear();
    }

    @Test
    void publicFile_authorizationStillEnforcedAndQueryMarkedInternal() {
        SysFile publicFile = file(true);
        AtomicBoolean internalDuringQuery = new AtomicBoolean();
        when(fileService.getFileInfo(fileId)).thenAnswer(inv -> {
            internalDuringQuery.set(SystemContext.isInternalQuery());
            return publicFile;
        });

        assertSame(publicFile, service.getPublicFile(fileId));
        assertTrue(internalDuringQuery.get());
        assertFalse(SystemContext.isInternalQuery(), "内部标记必须在调用结束后恢复");

        when(fileService.getFileInfo(fileId)).thenReturn(file(false));
        assertThrows(BusinessException.class, () -> service.getPublicFile(fileId));
    }

    @Test
    void shareCodeValidation_authorizationStillEnforced() {
        SysUserFileShare share = new SysUserFileShare();
        share.setId(UUID.randomUUID());
        share.setShareCode("code123");
        share.setFileId(fileId);
        share.setStatus(1);
        share.setShareType(2);
        share.setPassword(PasswordUtil.encryptPassword("secret"));
        share.setExpireAt(LocalDateTime.now().plusDays(1));
        when(shareService.getByShareCode("code123")).thenReturn(share);

        assertSame(share, service.validateShare("code123", "secret"), "BCrypt 哈希密码校验通过");
        assertThrows(BusinessException.class, () -> service.validateShare("code123", "wrong"));
        assertThrows(BusinessException.class, () -> service.validateShare("code123", null));
        assertThrows(BusinessException.class, () -> service.validateShare("missing", "secret"));

        share.setExpireAt(LocalDateTime.now().minusDays(1));
        assertThrows(BusinessException.class, () -> service.validateShare("code123", "secret"));
    }

    @Test
    void legacyPlaintextSharePassword_stillWorksOnceAndUpgradesToBcryptHash() {
        SysUserFileShare legacy = new SysUserFileShare();
        legacy.setId(UUID.randomUUID());
        legacy.setShareCode("legacy");
        legacy.setFileId(fileId);
        legacy.setStatus(1);
        legacy.setShareType(2);
        legacy.setPassword("plain-old-secret"); // 历史明文存储
        legacy.setExpireAt(LocalDateTime.now().plusDays(1));
        when(shareService.getByShareCode("legacy")).thenReturn(legacy);

        assertSame(legacy, service.validateShare("legacy", "plain-old-secret"),
                "历史明文分享密码必须兼容通过，不能破坏已有分享");
        assertTrue(PasswordUtil.isBcryptHash(legacy.getPassword()),
                "明文校验通过后必须升级为 BCrypt 哈希");
        assertTrue(PasswordUtil.verifyPassword("plain-old-secret", legacy.getPassword()));
        verify(shareService).upgradeLegacyPasswordHash(eq(legacy.getId()), anyString());

        // 升级后再校验（模拟下次请求读到的已是哈希）仍能通过，且不再重复升级
        when(shareService.getByShareCode("legacy")).thenReturn(legacy);
        assertSame(legacy, service.validateShare("legacy", "plain-old-secret"));
        verify(shareService, times(1)).upgradeLegacyPasswordHash(any(), anyString());
    }

    @Test
    void legacyPlaintextSharePassword_wrongPasswordRejectedWithoutUpgrade() {
        SysUserFileShare legacy = new SysUserFileShare();
        legacy.setId(UUID.randomUUID());
        legacy.setShareCode("legacy2");
        legacy.setFileId(fileId);
        legacy.setStatus(1);
        legacy.setShareType(2);
        legacy.setPassword("plain-old-secret");
        legacy.setExpireAt(LocalDateTime.now().plusDays(1));
        when(shareService.getByShareCode("legacy2")).thenReturn(legacy);

        assertThrows(BusinessException.class, () -> service.validateShare("legacy2", "wrong"));
        assertEquals("plain-old-secret", legacy.getPassword(), "校验失败不得升级/改动历史明文");
        verify(shareService, never()).upgradeLegacyPasswordHash(any(), anyString());
    }

    @Test
    void shareTypeOneDoesNotRequirePassword() {
        SysUserFileShare open = new SysUserFileShare();
        open.setId(UUID.randomUUID());
        open.setShareCode("open");
        open.setFileId(fileId);
        open.setStatus(1);
        open.setShareType(1);
        open.setExpireAt(LocalDateTime.now().plusDays(1));
        when(shareService.getByShareCode("open")).thenReturn(open);

        assertSame(open, service.validateShare("open", null));
        verify(shareService, never()).upgradeLegacyPasswordHash(any(), anyString());
    }

    @Test
    void authorizedShareReadsAreMarkedInternal() {
        AtomicBoolean internal = new AtomicBoolean();
        when(fileService.getFileInfo(fileId)).thenAnswer(inv -> {
            internal.set(SystemContext.isInternalQuery());
            return file(true);
        });
        when(fileService.download(fileId)).thenAnswer(inv -> {
            internal.set(SystemContext.isInternalQuery());
            return null;
        });

        service.getFileForShare(fileId);
        assertTrue(internal.get());
        internal.set(false);
        service.download(fileId);
        assertTrue(internal.get());
        assertFalse(SystemContext.isInternalQuery());
    }

    @Test
    void shareInfo_passwordShareWithoutPassword_returnsNeedPasswordInsteadOfThrowing() {
        SysUserFileShare share = passwordShare("secret-share", "secret");
        when(shareService.getByShareCode("secret-share")).thenReturn(share);

        PublicFileQueryService.ShareInfoResult result = service.getShareInfo("secret-share", null);
        assertSame(share, result.share());
        assertTrue(result.needPassword(), "密码分享未带密码必须返回 needPassword=true，供前端展示密码框");
        // 传空串同样视为未带密码
        assertTrue(service.getShareInfo("secret-share", "   ").needPassword());
        verify(shareService, never()).upgradeLegacyPasswordHash(any(), anyString());
    }

    @Test
    void shareInfo_passwordShareWrongPassword_throwsPasswordError() {
        SysUserFileShare share = passwordShare("secret-share2", "secret");
        when(shareService.getByShareCode("secret-share2")).thenReturn(share);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.getShareInfo("secret-share2", "wrong"));
        assertTrue(ex.getMessage().contains("密码错误"), "错误密码必须仍抛「密码错误」，前端据此提示");
    }

    @Test
    void shareInfo_passwordShareCorrectPassword_returnsPassedInfo() {
        SysUserFileShare share = passwordShare("secret-share3", "secret");
        when(shareService.getByShareCode("secret-share3")).thenReturn(share);

        PublicFileQueryService.ShareInfoResult result = service.getShareInfo("secret-share3", "secret");
        assertSame(share, result.share());
        assertFalse(result.needPassword(), "密码校验通过后 needPassword=false，返回完整信息");
    }

    @Test
    void shareInfo_publicShareDoesNotNeedPassword() {
        SysUserFileShare share = new SysUserFileShare();
        share.setId(UUID.randomUUID());
        share.setShareCode("open-info");
        share.setFileId(fileId);
        share.setStatus(1);
        share.setShareType(1);
        when(shareService.getByShareCode("open-info")).thenReturn(share);

        PublicFileQueryService.ShareInfoResult result = service.getShareInfo("open-info", null);
        assertSame(share, result.share());
        assertFalse(result.needPassword(), "公开分享（shareType=1）行为不变，不需要密码");
    }

    @Test
    void shareInfo_expiredOrMissing_throws() {
        SysUserFileShare expired = passwordShare("expired-share", "secret");
        expired.setExpireAt(LocalDateTime.now().minusDays(1));
        when(shareService.getByShareCode("expired-share")).thenReturn(expired);
        BusinessException expiredEx = assertThrows(BusinessException.class,
                () -> service.getShareInfo("expired-share", null));
        assertTrue(expiredEx.getMessage().contains("过期"));

        BusinessException missing = assertThrows(BusinessException.class,
                () -> service.getShareInfo("missing-share", null));
        assertTrue(missing.getMessage().contains("失效"));
    }

    @Test
    void shareInfo_previewAndDownloadStillRequirePassword() {
        SysUserFileShare share = passwordShare("strict-share", "secret");
        when(shareService.getByShareCode("strict-share")).thenReturn(share);

        // 严格校验（preview/download 使用）对无密码/错误密码必须抛出，行为不变
        assertThrows(BusinessException.class, () -> service.validateShare("strict-share", null));
        assertThrows(BusinessException.class, () -> service.validateShare("strict-share", "wrong"));
        assertSame(share, service.validateShare("strict-share", "secret"));
    }

    private SysUserFileShare passwordShare(String code, String plainPassword) {
        SysUserFileShare share = new SysUserFileShare();
        share.setId(UUID.randomUUID());
        share.setShareCode(code);
        share.setFileId(fileId);
        share.setStatus(1);
        share.setShareType(2);
        share.setPassword(PasswordUtil.encryptPassword(plainPassword));
        share.setExpireAt(LocalDateTime.now().plusDays(1));
        return share;
    }

    private static SysFile file(boolean isPublic) {
        SysFile file = new SysFile();
        file.setId(UUID.randomUUID());
        file.setFileName("shared.txt");
        file.setIsPublic(isPublic);
        return file;
    }
}
