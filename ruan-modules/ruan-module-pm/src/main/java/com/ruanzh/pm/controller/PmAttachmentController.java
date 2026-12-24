package com.ruanzh.pm.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.base.BaseController;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmApiScopes;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.vo.PmUploadVO;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * PM 附件上传/受控下载接口（PM 技术设计 §4.6 / §6.6，2 个端点；PRD §8.3.3(4)）。
 *
 * <ul>
 *     <li>{@code POST /api/pm/upload}：内部上传（scope {@code file:upload}，必带 {@code projectId}，项目成员）：
 *         复用现有 {@code sys_file} 上传能力（{@code FileService}），<b>不创建 {@code sys_user_file}「我的文件」记录</b>；
 *         可选带 {@code ownerType/ownerId}（{@code task|standard}）同时写 {@code pm_task_attachment} 关联行并记录
 *         {@code operation=attachment} 活动；</li>
 *     <li>{@code GET /api/pm/attachment/{attachmentId}/download}：受控下载（项目域 {@code pm:attachment:read}；
 *         仅此端点内部查 {@code sys_file} 豁免 owner-scope；{@code context.attachments[].downloadUrl} 指向此端点，
 *         不暴露 {@code sys_file.url} 直链）。</li>
 * </ul>
 *
 * <p>所有端点同时标注 {@code @ApiScope} + {@code @ApiKeyPermission}（系统域准入码）+ {@code @OperationLog}；
 * 写接口（上传）标注 {@code @Idempotent}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "PM 附件上传下载接口")
@RequestMapping("/api/pm")
@RequiredArgsConstructor
public class PmAttachmentController extends BaseController {

    private final PmTaskAttachmentBizService pmTaskAttachmentBizService;

    /**
     * PM 内部上传（必带 projectId；scope file:upload；项目成员；不建 sys_user_file 记录）。
     *
     * @param projectId 项目 ID（必填）
     * @param ownerType 可选挂载对象类型：task|standard（与 ownerId 同时给）
     * @param ownerId   可选挂载对象 ID
     * @param file      上传文件
     * @return 上传结果（fileId；带挂载时含 attachmentId 与受控 downloadUrl）
     */
    @PostMapping("/upload")
    @Operation(summary = "PM 内部上传文件")
    @ApiScope(PmApiScopes.FILE_UPLOAD)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "上传附件", description = "PM 内部上传文件（复用 sys_file；不建 sys_user_file；可选挂到 task/standard）",
            recordParams = false)
    @Idempotent
    public Result<PmUploadVO> upload(@RequestParam("projectId") @Parameter(description = "项目ID（必填）") UUID projectId,
                                     @RequestParam(value = "ownerType", required = false)
                                     @Parameter(description = "挂载对象类型：task|standard（可选，与 ownerId 同时给）") String ownerType,
                                     @RequestParam(value = "ownerId", required = false)
                                     @Parameter(description = "挂载对象ID（可选）") UUID ownerId,
                                     @RequestParam("file") @Parameter(description = "上传文件") MultipartFile file) {
        return success(pmTaskAttachmentBizService.upload(projectId, ownerType, ownerId, file));
    }

    /**
     * 受控下载附件（项目域 {@code pm:attachment:read}；内部身份读 sys_file 豁免 owner-scope）。
     *
     * @param attachmentId 附件关联 ID
     * @param response     HTTP 响应（写文件流）
     */
    @GetMapping("/attachment/{attachmentId}/download")
    @Operation(summary = "受控下载附件")
    @ApiScope(PmApiScopes.READ)
    @ApiKeyPermission(PmPermissionCodes.MODULE_ACCESS)
    @OperationLog(module = "项目管理", action = "下载附件", description = "受控下载附件（pm:attachment:read；sys_file owner-scope 豁免仅此端点）",
            recordParams = false)
    public void download(@PathVariable @Parameter(description = "附件关联ID") UUID attachmentId,
                         HttpServletResponse response) {
        PmTaskAttachmentBizService.PmAttachmentDownload download =
                pmTaskAttachmentBizService.resolveDownload(attachmentId);
        try (InputStream is = download.stream()) {
            response.setContentType(download.mimeType() != null
                    ? download.mimeType() : "application/octet-stream");
            String fileName = download.fileName() == null ? "attachment" : download.fileName();
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"" + URLEncoder.encode(fileName, StandardCharsets.UTF_8) + "\"");
            if (download.fileSize() != null) {
                response.setHeader("Content-Length", String.valueOf(download.fileSize()));
            }
            is.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("文件下载失败");
        }
    }
}
