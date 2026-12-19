package com.ruanzh.file.controller;
import java.util.UUID;

import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.entity.vo.ShareFileVO;
import com.ruanzh.file.service.PublicFileQueryService;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 公开文件接口 — 无需登录，绕开 Sa-Token 拦截器
 * <p>
 * 数据访问统一走 {@link PublicFileQueryService}：先做公开性/分享码授权，
 * 再由该服务显式声明内部查询身份读取，避免匿名查询被数据权限 1=0 误伤，
 * 也避免公开接口裸查表。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/public/file-share")
@Tag(name = "公开文件接口（无需登录）")
@RequiredArgsConstructor
public class PublicFileController {

    private final PublicFileQueryService publicFileQueryService;

    // ==================== 管理员标记的公开文件 ====================

    @GetMapping("/{id}/download")
    @Operation(summary = "公开下载文件（免登录）")
    public void publicDownload(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = publicFileQueryService.getPublicFile(id);
        streamFile(sysFile, response, false);
    }

    @GetMapping("/{id}/preview")
    @Operation(summary = "公开预览文件（免登录）")
    public void publicPreview(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = publicFileQueryService.getPublicFile(id);
        streamFile(sysFile, response, true);
    }

    // ==================== 用户分享码访问 ====================

    @GetMapping("/share/{shareCode}/info")
    @Operation(summary = "获取分享文件信息（含分享元数据；密码分享未带密码时返回 needPassword=true 供前端展示密码框）")
    public ShareFileVO getShareFileInfo(@PathVariable String shareCode,
                                        @RequestParam(required = false) String password) {
        // 密码分享未带密码时不抛错，返回 needPassword=true + 元信息，前端据此展示密码输入框；
        // 带密码但错误时抛「密码错误」，前端据此提示。preview/download 仍用 validateShare 严格鉴权。
        PublicFileQueryService.ShareInfoResult shareInfo =
                publicFileQueryService.getShareInfo(shareCode, password);
        SysUserFileShare share = shareInfo.share();
        SysFile file = publicFileQueryService.getFileForShare(share.getFileId());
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
        vo.setNeedPassword(shareInfo.needPassword());
        return vo;
    }

    @GetMapping("/share/{shareCode}/download")
    @Operation(summary = "通过分享码下载文件")
    public void shareDownload(@PathVariable String shareCode,
                              @RequestParam(required = false) String password,
                              HttpServletResponse response) {
        SysUserFileShare share = publicFileQueryService.validateShare(shareCode, password);
        SysFile sysFile = publicFileQueryService.getFileForShare(share.getFileId());
        publicFileQueryService.consumeDownload(share);
        streamFile(sysFile, response, false);
    }

    @GetMapping("/share/{shareCode}/preview")
    @Operation(summary = "通过分享码预览文件（预览不计入下载次数）")
    public void sharePreview(@PathVariable String shareCode,
                             @RequestParam(required = false) String password,
                             HttpServletResponse response) {
        SysUserFileShare share = publicFileQueryService.validateShare(shareCode, password);
        SysFile sysFile = publicFileQueryService.getFileForShare(share.getFileId());
        streamFile(sysFile, response, true);
    }

    // ==================== 内部方法 ====================

    private void streamFile(SysFile sysFile, HttpServletResponse response, boolean isPreview) {
        try (InputStream is = publicFileQueryService.download(sysFile.getId())) {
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
