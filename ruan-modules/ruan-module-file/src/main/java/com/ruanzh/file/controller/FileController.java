package com.ruanzh.file.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.base.BaseController;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.SysFileFolder;
import com.ruanzh.file.entity.SysUserFileShare;
import com.ruanzh.file.entity.dto.FileMoveDto;
import com.ruanzh.file.entity.vo.UserFileVO;
import com.ruanzh.file.entity.dto.FileQueryDto;
import com.ruanzh.file.entity.dto.FolderCreateDto;
import com.ruanzh.file.entity.dto.ShareCreateDto;
import com.ruanzh.file.entity.dto.ShareQueryDto;
import com.ruanzh.file.entity.vo.FileUploadVO;
import com.ruanzh.file.entity.vo.ShareListVO;
import com.ruanzh.file.service.FileOrchestrationService;
import com.ruanzh.file.service.FileService;
import com.ruanzh.file.service.impl.SysFileConfigServiceImpl;
import com.ruanzh.file.service.impl.SysFileFolderServiceImpl;
import com.ruanzh.file.service.impl.SysUserFileShareServiceImpl;
import com.ruanzh.file.service.impl.SysUserFileServiceImpl;
import com.ruanzh.web.exception.BusinessException;
import cn.dev33.satoken.annotation.SaCheckPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

/**
 * 文件存储接口
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/file/sys-file")
@Tag(name = "文件存储接口")
@RequiredArgsConstructor
public class FileController extends BaseController {

    private final FileService fileService;
    private final FileOrchestrationService fileOrchestrationService;
    private final SysFileConfigServiceImpl configService;
    private final SysFileFolderServiceImpl folderService;
    private final SysUserFileServiceImpl userFileService;
    private final SysUserFileShareServiceImpl shareService;

    // ==================== 文件上传 ====================

    @PostMapping("/upload")
    @Operation(summary = "上传文件")
    @SaCheckPermission("file:my:create")
    public FileUploadVO upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "configId", required = false) UUID configId,
            @RequestParam(value = "folderId", required = false) UUID folderId) {
        // 事务边界在应用层编排 Service，Controller 仅做参数绑定
        return fileOrchestrationService.upload(file, configId, folderId, getRequiredUserId());
    }

    @PostMapping("/upload/batch")
    @Operation(summary = "批量上传文件")
    @SaCheckPermission("file:my:create")
    public List<FileUploadVO> uploadBatch(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "configId", required = false) UUID configId) {
        // 不再 this.upload(...) 自调用：整批一次进入编排 Service 的同一事务
        return fileOrchestrationService.uploadBatch(files, configId, null, getRequiredUserId());
    }

    // ==================== 文件下载/预览 ====================

    @GetMapping("/{id}/download")
    @Operation(summary = "下载文件")
    @SaCheckPermission("file:my:view")
    public void download(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = fileService.getFileInfo(id);
        try (InputStream is = fileService.download(id)) {
            response.setContentType(sysFile.getMimeType() != null ? sysFile.getMimeType() : "application/octet-stream");
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"" + URLEncoder.encode(sysFile.getFileName(), StandardCharsets.UTF_8) + "\"");
            response.setHeader("Content-Length", String.valueOf(sysFile.getFileSize()));
            is.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            throw new BusinessException("文件下载失败");
        }
    }

    @GetMapping("/{id}/preview")
    @Operation(summary = "预览文件")
    @SaCheckPermission("file:my:view")
    public void preview(@PathVariable UUID id, HttpServletResponse response) {
        SysFile sysFile = fileService.getFileInfo(id);
        try (InputStream is = fileService.download(id)) {
            response.setContentType(sysFile.getMimeType() != null
                    ? sysFile.getMimeType() : "application/octet-stream");
            response.setHeader("Cache-Control", "public, max-age=3600");
            is.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            throw new BusinessException("文件预览失败");
        }
    }

    // ==================== 文件信息 ====================

    @GetMapping("/{id}")
    @Operation(summary = "获取文件详情")
    @SaCheckPermission("file:my:view")
    public SysFile getInfo(@PathVariable UUID id) {
        return fileService.getFileInfo(id);
    }

    @GetMapping("/page")
    @Operation(summary = "分页查询文件列表（管理端）")
    @SaCheckPermission("file:my:view")
    public Page<SysFile> page(FileQueryDto dto) {
        return fileService.page(dto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除文件")
    @SaCheckPermission("file:my:delete")
    public void delete(@PathVariable UUID id) {
        fileService.deleteFile(id);
    }

    // ==================== 文件分享 ====================

    @PostMapping("/share")
    @Operation(summary = "创建分享")
    @SaCheckPermission("file:my:create")
    public SysUserFileShare createShare(@Valid @RequestBody ShareCreateDto dto) {
        SysUserFileShare entity = new SysUserFileShare();
        entity.setFileId(dto.getFileId());
        entity.setShareType(dto.getShareType());
        entity.setPassword(dto.getPassword());
        entity.setExpireAt(dto.getExpireAt());
        entity.setDownloadLimit(dto.getDownloadLimit());
        return shareService.createEntity(entity);
    }

    @DeleteMapping("/share/{shareId}")
    @Operation(summary = "撤销分享")
    @SaCheckPermission("file:my:delete")
    public boolean revokeShare(@PathVariable UUID shareId) {
        return shareService.deleteEntity(shareId);
    }

    @GetMapping("/share/list")
    @Operation(summary = "我的分享列表")
    @SaCheckPermission("file:my:view")
    public Page<ShareListVO> listShares(ShareQueryDto query) {
        return shareService.pageMyShares(query);
    }

    // ==================== 用户文件（我的文件） ====================

    @GetMapping("/user/page")
    @Operation(summary = "我的文件列表")
    @SaCheckPermission("file:my:view")
    public Page<UserFileVO> userFilePage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) UUID folderId,
            @RequestParam(required = false) String fileName,
            @RequestParam(required = false) Boolean isFavorite) {
        UUID userId = getRequiredUserId();
        Page<UserFileVO> page = userFileService.pageByUser(userId, pageNum, pageSize, folderId, fileName, isFavorite);
        // 标记已分享的文件
        List<UUID> userFileIds = page.getRecords().stream().map(UserFileVO::getUserFileId).toList();
        Set<UUID> sharedIds = shareService.getSharedUserFileIds(userFileIds);
        page.getRecords().forEach(vo -> vo.setIsShared(sharedIds.contains(vo.getUserFileId())));
        return page;
    }

    @PostMapping("/user/folder")
    @Operation(summary = "创建文件夹")
    @SaCheckPermission("file:my:create")
    public SysFileFolder createFolder(@RequestBody FolderCreateDto dto) {
        UUID userId = getRequiredUserId();
        SysFileFolder entity = new SysFileFolder();
        entity.setName(dto.getName().trim());
        entity.setUserId(userId);
        entity.setParentId(dto.getParentId());
        return folderService.createEntity(entity);
    }

    @GetMapping("/user/folder/list")
    @Operation(summary = "我的文件夹列表")
    @SaCheckPermission("file:my:view")
    public List<SysFileFolder> listFolders() {
        UUID userId = getRequiredUserId();
        return folderService.listByUser(userId);
    }

    @PutMapping("/user/rename")
    @Operation(summary = "重命名文件")
    @SaCheckPermission("file:my:update")
    public void rename(@RequestParam UUID userFileId, @RequestParam String name) {
        UUID userId = getRequiredUserId();
        userFileService.rename(userFileId, name, userId);
    }

    @PostMapping("/user/move")
    @Operation(summary = "移动文件到文件夹")
    @SaCheckPermission("file:my:update")
    public void move(@RequestBody FileMoveDto dto) {
        UUID userId = getRequiredUserId();
        userFileService.move(dto, userId);
    }

    @PostMapping("/user/favorite/{userFileId}")
    @Operation(summary = "切换收藏")
    @SaCheckPermission("file:my:update")
    public void toggleFavorite(@PathVariable UUID userFileId) {
        UUID userId = getRequiredUserId();
        userFileService.toggleFavorite(userFileId, userId);
    }

    @DeleteMapping("/user/{userFileId}")
    @Operation(summary = "删除用户文件")
    @SaCheckPermission("file:my:delete")
    public void removeUserFile(@PathVariable UUID userFileId) {
        UUID userId = getRequiredUserId();
        userFileService.removeUserFile(userFileId, userId);
    }

    @PostMapping("/user/batch-delete")
    @Operation(summary = "批量删除用户文件")
    @SaCheckPermission("file:my:delete")
    public void batchRemoveUserFile(@RequestBody List<UUID> ids) {
        UUID userId = getRequiredUserId();
        userFileService.batchRemoveUserFile(ids, userId);
    }

    // ==================== 存储配置 ====================

    @GetMapping("/config/default")
    @Operation(summary = "获取默认存储配置")
    @SaCheckPermission("file:my:view")
    public SysFileConfig getDefaultConfig() {
        return configService.getById(null);
    }

    // ==================== 工具方法 ====================

    private UUID getRequiredUserId() {
        UUID userId = getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        return userId;
    }
}
