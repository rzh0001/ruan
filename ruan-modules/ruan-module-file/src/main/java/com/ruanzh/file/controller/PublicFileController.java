package com.ruanzh.file.controller;
import java.util.UUID;

import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.entity.vo.ShareFileVO;
import com.ruanzh.file.service.FileService;
import com.ruanzh.file.service.impl.SysUserFileShareServiceImpl;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * 公开文件接口 — 无需登录，绕开 Sa-Token 拦截器
 * <p>
 * 用途：
 * 1. 管理员标记的公开文件（公告、安装包等）
 * 2. 用户分享的文件（通过分享码访问）
 */
@RestController
@RequestMapping("/api/public/file-share")
@Tag(name = "公开文件接口（无需登录）")
@RequiredArgsConstructor
public class PublicFileController {

    private final FileService fileService;
    private final SysUserFileShareServiceImpl shareService;

    // ==================== 管理员标记的公开文件 ====================

    @GetMapping("/{id}/download")
    @Operation(summary = "公开下载文件（免登录）")
    public void publicDownload(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = getPublicFile(id);
        streamFile(sysFile, response, false);
    }

    @GetMapping("/{id}/preview")
    @Operation(summary = "公开预览文件（免登录）")
    public void publicPreview(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = getPublicFile(id);
        streamFile(sysFile, response, true);
    }

    // ==================== 用户分享码访问 ====================

    @GetMapping("/share/{shareCode}/info")
    @Operation(summary = "获取分享文件信息（含分享元数据，密码保护时需要传 password 参数验证）")
    public ShareFileVO getShareFileInfo(@PathVariable String shareCode,
                                        @RequestParam(required = false) String password) {
        SysUserFileShare share = validateShare(shareCode, password);
        SysFile file = fileService.getFileInfo(share.getFileId());
        ShareFileVO vo = new ShareFileVO();
        vo.setFileId(file.getId());
        vo.setFileName(file.getFileName());
        vo.setFileSize(file.getFileSize());
        vo.setExtension(file.getExtension());
        vo.setMimeType(file.getMimeType());
        vo.setShareType(share.getShareType());
        vo.setShareCode(share.getShareCode());
        vo.setExpireAt(share.getExpireAt());
        vo.setDownloadLimit(share.getDownloadLimit());
        vo.setDownloadCount(share.getDownloadCount());
        vo.setSharerNickname(share.getSharerNickname());
        vo.setRemark(share.getRemark());
        return vo;
    }

    @GetMapping("/share/{shareCode}/download")
    @Operation(summary = "通过分享码下载文件")
    public void shareDownload(@PathVariable String shareCode,
                              @RequestParam(required = false) String password,
                              HttpServletResponse response) {
        SysUserFileShare share = validateShare(shareCode, password);
        SysFile sysFile = fileService.getFileInfo(share.getFileId());
        shareService.consumeDownload(share);
        streamFile(sysFile, response, false);
    }

    @GetMapping("/share/{shareCode}/preview")
    @Operation(summary = "通过分享码预览文件（预览不计入下载次数）")
    public void sharePreview(@PathVariable String shareCode,
                             @RequestParam(required = false) String password,
                             HttpServletResponse response) {
        SysUserFileShare share = validateShare(shareCode, password);
        SysFile sysFile = fileService.getFileInfo(share.getFileId());
        streamFile(sysFile, response, true);
    }

    // ==================== 内部方法 ====================

    private SysFile getPublicFile(UUID id) {
        SysFile sysFile = fileService.getFileInfo(id);
        if (sysFile == null || !Boolean.TRUE.equals(sysFile.getIsPublic())) {
            throw new BusinessException("文件不存在");
        }
        return sysFile;
    }

    private SysUserFileShare validateShare(String shareCode, String password) {
        SysUserFileShare share = shareService.getByShareCode(shareCode);
        if (share == null) {
            throw new BusinessException("分享不存在或已失效");
        }
        if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("分享已过期");
        }
        if (share.getShareType() == 2) {
            if (password == null || !password.equals(share.getPassword())) {
                throw new BusinessException("密码错误");
            }
        }
        return share;
    }

    private void streamFile(SysFile sysFile, HttpServletResponse response, boolean isPreview) {
        try (InputStream is = fileService.download(sysFile.getId())) {
            response.setContentType(sysFile.getMimeType() != null
                    ? sysFile.getMimeType() : "application/octet-stream");
            if (!isPreview) {
                response.setHeader("Content-Disposition",
                        "attachment; filename=\""
                        + URLEncoder.encode(sysFile.getFileName(), StandardCharsets.UTF_8) + "\"");
            } else {
                response.setHeader("Cache-Control", "public, max-age=3600");
            }
            response.setHeader("Content-Length", String.valueOf(sysFile.getFileSize()));
            is.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("文件操作失败");
        }
    }
}
