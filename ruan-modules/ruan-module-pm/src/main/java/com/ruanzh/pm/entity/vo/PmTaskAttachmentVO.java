package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 任务附件关联视图对象（{@code pm_task_attachment}，复用 {@code sys_file} 存储；不暴露 deleted/delete_time）。
 *
 * <p>{@code downloadUrl} 指向受控下载端点 {@code GET /api/pm/attachment/{attachmentId}/download}
 * （禁止暴露 {@code sys_file.url} 直链或 public 预览地址）。</p>
 *
 * @param id         附件关联 ID（UUID v7）
 * @param projectId  所属项目
 * @param fileId     文件 ID（sys_file.id）
 * @param ownerType  挂载对象类型：activity|task|standard
 * @param ownerId    挂载对象 ID
 * @param fileName   文件名（sys_file.file_name）
 * @param mimeType   文件 MIME 类型（sys_file.mime_type）
 * @param fileSize   文件字节数（sys_file.file_size）
 * @param downloadUrl 受控下载地址（/api/pm/attachment/{attachmentId}/download）
 * @param created    创建时间
 * @param createdBy  创建人
 * @param updated    更新时间
 * @param updatedBy  更新人
 * @param version    乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "任务附件关联视图对象")
public record PmTaskAttachmentVO(
        @Schema(description = "附件关联ID") UUID id,
        @Schema(description = "所属项目") UUID projectId,
        @Schema(description = "文件ID（sys_file.id）") UUID fileId,
        @Schema(description = "挂载对象类型：activity|task|standard") String ownerType,
        @Schema(description = "挂载对象ID") UUID ownerId,
        @Schema(description = "文件名") String fileName,
        @Schema(description = "文件MIME类型") String mimeType,
        @Schema(description = "文件大小") Long fileSize,
        @Schema(description = "受控下载地址：/api/pm/attachment/{attachmentId}/download") String downloadUrl,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
