package com.ruanzh.file.service;

import com.ruanzh.context.SystemContext;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.service.impl.SysUserFileShareServiceImpl;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 经过授权的公开文件查询服务。
 * <p>
 * 公开接口不允许裸查表：本服务先校验 isPublic / 分享码与密码，再用显式的
 * {@link SystemContext#callAsInternal} 声明内部查询身份读取数据。
 * 未登录的普通查询仍由数据权限方言默认注入 {@code 1 = 0}。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class PublicFileQueryService {

    private final FileService fileService;
    private final SysUserFileShareServiceImpl shareService;

    /** 管理员标记的公开文件：先确认 isPublic，再读取元数据/流。 */
    public SysFile getPublicFile(UUID fileId) {
        return SystemContext.callAsInternal(() -> {
            SysFile file = fileService.getFileInfo(fileId);
            if (file == null || !Boolean.TRUE.equals(file.getIsPublic())) {
                throw new BusinessException("文件不存在");
            }
            return file;
        });
    }

    /** 分享码校验（含有效期与密码），校验通过才返回分享记录。 */
    public SysUserFileShare validateShare(String shareCode, String password) {
        return SystemContext.callAsInternal(() -> {
            SysUserFileShare share = shareService.getByShareCode(shareCode);
            if (share == null) {
                throw new BusinessException("分享不存在或已失效");
            }
            if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
                throw new BusinessException("分享已过期");
            }
            if (Integer.valueOf(2).equals(share.getShareType())) {
                verifySharePassword(share, password);
            }
            return share;
        });
    }

    /**
     * 分享信息查询（/info 接口使用）：存在性与有效期校验与 {@link #validateShare} 一致，
     * 但对密码分享在未提供密码时不抛错，而是返回 {@code needPassword=true} 标记，
     * 供前端展示「请输入访问密码」输入框（接口只返回元信息，不含文件内容/下载地址）；
     * 提供了密码但错误时仍抛「密码错误」，供前端区分「需输入密码」与「密码错误」。
     * <p>/preview、/download 仍走严格校验 {@link #validateShare}，鉴权不变。</p>
     */
    public ShareInfoResult getShareInfo(String shareCode, String password) {
        return SystemContext.callAsInternal(() -> {
            SysUserFileShare share = shareService.getByShareCode(shareCode);
            if (share == null) {
                throw new BusinessException("分享不存在或已失效");
            }
            if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
                throw new BusinessException("分享已过期");
            }
            if (Integer.valueOf(2).equals(share.getShareType())) {
                if (password == null || password.isBlank()) {
                    return new ShareInfoResult(share, true);
                }
                verifySharePassword(share, password);
            }
            return new ShareInfoResult(share, false);
        });
    }

    /** /info 接口的分享校验结果：share 为分享记录，needPassword=true 表示密码分享尚未通过密码校验 */
    public record ShareInfoResult(SysUserFileShare share, boolean needPassword) {
    }

    /**
     * 校验密码分享的访问密码：BCrypt 用 {@link PasswordUtil#verifyPassword} 常量时间校验；
     * 兼容历史明文存储——明文比对通过后立即升级为 BCrypt 哈希（一次迁移，后续按哈希校验）。
     * 明文兼容分支使用 {@link MessageDigest#isEqual} 做常量时间比较。
     */
    private void verifySharePassword(SysUserFileShare share, String password) {
        String stored = share.getPassword();
        if (password == null || stored == null) {
            throw new BusinessException("密码错误");
        }
        if (PasswordUtil.isBcryptHash(stored)) {
            if (!PasswordUtil.verifyPassword(password, stored)) {
                throw new BusinessException("密码错误");
            }
            return;
        }
        // 历史明文数据：兼容校验一次，成功后升级为哈希，避免长期明文存储
        boolean matches = MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            throw new BusinessException("密码错误");
        }
        String hashed = PasswordUtil.encryptPassword(password);
        shareService.upgradeLegacyPasswordHash(share.getId(), hashed);
        share.setPassword(hashed);
    }

    /** 分享已校验通过后按 fileId 读取文件元数据。 */
    public SysFile getFileForShare(UUID fileId) {
        return SystemContext.callAsInternal(() -> fileService.getFileInfo(fileId));
    }

    /** 分享已校验通过后的下载计数更新。 */
    public void consumeDownload(SysUserFileShare share) {
        SystemContext.runAsInternal(() -> shareService.consumeDownload(share));
    }

    /** 分享已校验通过后的文件流读取。 */
    public InputStream download(UUID fileId) {
        return SystemContext.callAsInternal(() -> fileService.download(fileId));
    }
}
