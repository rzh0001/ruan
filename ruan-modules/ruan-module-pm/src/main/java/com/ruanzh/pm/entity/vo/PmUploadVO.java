package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * 内部上传结果（{@code POST /api/pm/upload}）：返回 {@code fileId}（{@code sys_file.id}）；
 * 若带 {@code ownerType/ownerId} 同时挂载为 {@code pm_task_attachment}，返回 {@code attachmentId} 与受控下载地址。
 *
 * @param fileId       文件 ID（sys_file.id）
 * @param fileName     文件名
 * @param fileSize     文件大小
 * @param mimeType     文件 MIME 类型
 * @param attachmentId 附件关联 ID（未挂载时为 null）
 * @param ownerType    挂载对象类型：task|standard（未挂载时为 null）
 * @param ownerId      挂载对象 ID（未挂载时为 null）
 * @param downloadUrl  受控下载地址（未挂载时为 null）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "PM 内部上传结果")
public record PmUploadVO(
        @Schema(description = "文件ID（sys_file.id）") UUID fileId,
        @Schema(description = "文件名") String fileName,
        @Schema(description = "文件大小") Long fileSize,
        @Schema(description = "文件MIME类型") String mimeType,
        @Schema(description = "附件关联ID（未挂载为null）") UUID attachmentId,
        @Schema(description = "挂载对象类型：task|standard") String ownerType,
        @Schema(description = "挂载对象ID") UUID ownerId,
        @Schema(description = "受控下载地址") String downloadUrl) {
}
