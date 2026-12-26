package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.context.SystemContext;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.FileService;
import com.ruanzh.file.storage.FileStorage;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.constant.PmStatus;
import com.ruanzh.pm.dao.PmTaskAttachmentMapper;
import com.ruanzh.pm.dao.PmTaskMapper;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskAttachment;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.vo.PmTaskAttachmentVO;
import com.ruanzh.pm.entity.vo.PmUploadVO;
import com.ruanzh.pm.permission.ProjectPermissionService;
import com.ruanzh.pm.service.PmTaskAttachmentService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static com.ruanzh.file.entity.table.SysFileTableDef.SYS_FILE;
import static com.ruanzh.pm.entity.table.PmTaskAttachmentTableDef.PM_TASK_ATTACHMENT;
import static com.ruanzh.pm.entity.table.PmTaskStandardTableDef.PM_TASK_STANDARD;
import static com.ruanzh.pm.entity.table.PmTaskTableDef.PM_TASK;

/**
 * 任务附件业务服务（{@code pm_task_attachment}，复用 {@code sys_file} 存储；PM 技术设计 §4.6 / §6.6 / PRD §8.3.3(4)）。
 *
 * <ul>
 *     <li>{@code POST /api/pm/upload}：内部上传（系统准入 {@code pm:module:access} + 项目域
 *         {@code pm:attachment:upload}，必带 {@code projectId}）：
 *         复用 {@link FileService#prepareUpload}（去重/大小/类型校验）并落 {@code sys_file} 记录，
 *         <b>不创建 {@code sys_user_file}「我的文件」记录</b>；若同时带 {@code ownerType/ownerId}
 *         （{@code task|standard}）则写 {@code pm_task_attachment} 关联行（调 {@code FileService.incrementRef}）
 *         并写一条 {@code operation=attachment} 活动。入口先经
 *         {@link ProjectPermissionService#require(UUID, String)} 判权：API Key 须 {@code key.allowedPermissionCodes}
 *         含 {@code pm:attachment:upload} 且项目角色持有该码（非成员 404 / 无码或只读 key 403），
 *         web 按项目角色码判权；全部判权在对象存储上传与 {@code sys_file} 落库之前完成。</li>
 *     <li>{@code GET /api/pm/attachment/{attachmentId}/download}：受控下载（项目域 {@code pm:attachment:read}；
 *         先查 {@code pm_task_attachment}（受项目数据权限过滤）→ 再按实体 projectId 判权 → 内部身份读
 *         {@code sys_file}（<b>仅此端点豁免 sys_file owner-scope</b>）→ 返回文件流元数据）。</li>
 *     <li>评论/证据挂载（供 {@code PmTaskActivityBizService}/{@code PmTaskBizService} 复用）：
 *         {@link #linkFiles} 按 {@code owner_type=activity|standard} 写关联行并 {@code incrementRef}；
 *         同 {@code owner_type+owner_id+file_id} 重复挂载走业务幂等（已存在则复用，不重复 incrementRef）。</li>
 * </ul>
 *
 * <p><b>引用计数闭环</b>：写 {@code pm_task_attachment} 时调 {@code FileService.incrementRef(fileId)}（<b>唯一</b>
 * 增加来源：每条 PM 附件关联只 +1，{@link #upload} 落 sys_file 时不加计数，避免带挂载上传 +2 导致对象永不回收）；
 * 逻辑删任务/标准时子表保留不 decrement（任务证据不丢）。{@code downloadUrl} 一律指向受控下载端点
 * {@code /api/pm/attachment/{attachmentId}/download}，不暴露 {@code sys_file.url} 直链。</p>
 *
 * <p><b>已知限制（非阻断）</b>：通用 {@code @Idempotent} 参数摘要按类型跳过 {@code MultipartFile}
 * （见 {@code IdempotentKeys.SKIPPED_TYPES}），因此同账户同 projectId/owner 参数在 10s 防重窗口内
 * 连续上传不同文件会被判「重复请求」；如需精细防重，可由后续为上传参数补文件摘要。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PmTaskAttachmentBizService {

    /** 受控下载端点前缀（attachmentId 由 {@link #downloadUrl(UUID)} 拼接）。 */
    public static final String DOWNLOAD_URL_PREFIX = "/api/pm/attachment/";

    private final PmTaskAttachmentService pmTaskAttachmentService;
    private final PmTaskAttachmentMapper pmTaskAttachmentMapper;
    private final PmTaskMapper pmTaskMapper;
    private final PmTaskStandardMapper pmTaskStandardMapper;
    private final FileService fileService;
    private final SysFileMapper sysFileMapper;
    private final ProjectPermissionService projectPermissionService;
    private final PmTaskActivityLog pmTaskActivityLog;
    private final List<FileStorage> storageList;

    /**
     * PM 内部上传（{@code POST /api/pm/upload}）：上传文件到 {@code sys_file}（不建 {@code sys_user_file}），
     * 可选同时挂到任务（{@code ownerType=task|standard} + {@code ownerId}）并写 {@code operation=attachment} 活动。
     *
     * <p><b>引用计数口径</b>（PRD §5.6.1：写 {@code pm_task_attachment} 时 {@code incrementRef} 一次）：本端点只
     * 解析/落 {@code sys_file} 记录（MD5 复用不在这里改 ref_count），{@code sys_file.ref_count} 的维护<b>唯一来源</b>
     * 是 {@link #linkFiles} 的 {@code FileService.incrementRef}（每条 PM 附件关联 +1）。因此本端点带挂载上传
     * 最终 ref_count 相对上传前 +1；同 owner+file 重复挂载幂等（不重复 +1）；不挂载上传时不产生 PM 引用（不 +1），
     * 文件由上传人自己的「我的文件」/后续引用管理（本端点不建 {@code sys_user_file} 记录）。</p>
     *
     * @param projectId 项目 ID（必填；当前账户须具备该项目 {@code pm:attachment:upload}）
     * @param ownerType 可选挂载对象类型：task|standard（与 ownerId 同时给或同时不给）
     * @param ownerId   可选挂载对象 ID
     * @param file      上传文件
     * @return 上传结果（fileId；带挂载时含 attachmentId 与受控 downloadUrl）
     */
    @Transactional(rollbackFor = Exception.class)
    public PmUploadVO upload(UUID projectId, String ownerType, UUID ownerId, MultipartFile file) {
        UUID accountId = projectPermissionService.requireCurrentAccountId();
        if (projectId == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员");
        }
        // 细粒度写权限必须在对象存储上传与 sys_file 落库之前校验：
        // API Key 由 ProjectPermissionService.require 先判 key.allowedPermissionCodes 再判项目角色码；web 按项目角色码判权
        projectPermissionService.require(projectId, PmPermissionCodes.ATTACHMENT_UPLOAD);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "上传文件不能为空");
        }
        boolean hasOwnerType = ownerType != null && !ownerType.isBlank();
        boolean hasOwnerId = ownerId != null;
        if (hasOwnerType != hasOwnerId) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "ownerType 与 ownerId 必须同时提供");
        }
        UUID taskId = null;
        if (hasOwnerType) {
            String type = ownerType.trim();
            if (PmStatus.OWNER_TASK.equals(type)) {
                taskId = ownerId;
                requireTaskInProject(ownerId, projectId);
            } else if (PmStatus.OWNER_STANDARD.equals(type)) {
                PmTaskStandard standard = pmTaskStandardMapper.selectOneByQuery(QueryWrapper.create()
                        .where(PM_TASK_STANDARD.ID.eq(ownerId)));
                if (standard == null || !projectId.equals(standard.getProjectId())) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "验收标准不存在");
                }
                taskId = standard.getTaskId();
            } else {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "ownerType 只能是 task 或 standard");
            }
        }

        // 1) 对象存储上传 + 校验（网络 I/O，事务外语义由 FileService 内部处理）：失败不落库
        PendingUpload pending = fileService.prepareUpload(file, null, null);
        try {
            // 2) 落 sys_file（内部身份：sys_file 是 owner-scoped，跨用户 MD5 去重复用需豁免 owner-scope）
            SysFile sysFile = persistSysFile(pending);
            UUID attachmentId = null;
            if (hasOwnerType) {
                String type = ownerType.trim();
                PmTaskAttachment attachment = linkFiles(projectId, type, ownerId, List.of(sysFile.getId())).get(0);
                attachmentId = attachment.getId();
                String fileName = sysFile.getFileName() != null ? sysFile.getFileName() : pending.originalName();
                pmTaskActivityLog.append(taskId, projectId, PmStatus.OP_ATTACHMENT, null,
                        PmTaskActivityLog.attachmentMetadata(type, ownerId, fileName), null, null);
            }
            return new PmUploadVO(sysFile.getId(), sysFile.getFileName() != null
                    ? sysFile.getFileName() : pending.originalName(), sysFile.getFileSize(), sysFile.getMimeType(),
                    attachmentId, hasOwnerType ? ownerType.trim() : null, hasOwnerType ? ownerId : null,
                    attachmentId == null ? null : downloadUrl(attachmentId));
        } catch (RuntimeException e) {
            // 事务回滚后补偿删除本次新上传的对象存储文件（MD5 复用已有对象不碰）
            compensateUpload(pending);
            throw e;
        }
    }

    /**
     * 把文件挂到指定对象（评论活动 / 验收标准）：写 {@code pm_task_attachment} 并 {@code incrementRef}。
     *
     * <p>同 {@code owner_type+owner_id+file_id} 已存在时幂等复用（不重复写行、不重复 incrementRef）；
     * 文件不存在 → 400；{@code fileIds} 为空返回空列表。</p>
     *
     * @param projectId 项目 ID
     * @param ownerType 挂载对象类型：activity|standard|task
     * @param ownerId   挂载对象 ID
     * @param fileIds   文件 ID（sys_file.id）列表
     * @return 对应的附件关联行（顺序同入参去重后）
     */
    public List<PmTaskAttachment> linkFiles(UUID projectId, String ownerType, UUID ownerId, List<UUID> fileIds) {
        List<PmTaskAttachment> result = new ArrayList<>();
        if (fileIds == null || fileIds.isEmpty()) {
            return result;
        }
        Set<UUID> unique = new LinkedHashSet<>();
        for (UUID fileId : fileIds) {
            if (fileId != null) {
                unique.add(fileId);
            }
        }
        for (UUID fileId : unique) {
            SysFile sysFile = findSysFile(fileId);
            if (sysFile == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "附件文件不存在: " + fileId);
            }
            PmTaskAttachment existing = pmTaskAttachmentMapper.selectOneByQuery(QueryWrapper.create()
                    .where(PM_TASK_ATTACHMENT.OWNER_TYPE.eq(ownerType))
                    .and(PM_TASK_ATTACHMENT.OWNER_ID.eq(ownerId))
                    .and(PM_TASK_ATTACHMENT.FILE_ID.eq(fileId)));
            if (existing != null) {
                result.add(existing);
                continue;
            }
            PmTaskAttachment attachment = new PmTaskAttachment();
            attachment.setProjectId(projectId);
            attachment.setFileId(fileId);
            attachment.setOwnerType(ownerType);
            attachment.setOwnerId(ownerId);
            pmTaskAttachmentService.save(attachment);
            // 引用计数闭环：写关联行时 incrementRef（逻辑删不 decrement，证据不丢）
            fileService.incrementRef(fileId);
            result.add(attachment);
        }
        return result;
    }

    /**
     * 任务相关全部附件（上下文装配用）：owner 为任务本体 / 该任务的验收标准 / 该任务的活动（含评论附件）。
     *
     * @param task        任务
     * @param standardIds 该任务的验收标准 ID 列表
     * @param activityIds 该任务的活动 ID 列表
     * @return 附件 VO 列表（按 created 升序；含 fileName/mimeType/fileSize/downloadUrl）
     */
    public List<PmTaskAttachmentVO> listByTask(PmTask task, List<UUID> standardIds, List<UUID> activityIds) {
        if (task == null || task.getId() == null) {
            return new ArrayList<>();
        }
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(PM_TASK_ATTACHMENT.PROJECT_ID.eq(task.getProjectId()));
        QueryCondition ownerCondition = PM_TASK_ATTACHMENT.OWNER_TYPE.eq(PmStatus.OWNER_TASK)
                .and(PM_TASK_ATTACHMENT.OWNER_ID.eq(task.getId()));
        if (standardIds != null && !standardIds.isEmpty()) {
            ownerCondition = ownerCondition.or(PM_TASK_ATTACHMENT.OWNER_TYPE.eq(PmStatus.OWNER_STANDARD)
                    .and(PM_TASK_ATTACHMENT.OWNER_ID.in(standardIds)));
        }
        if (activityIds != null && !activityIds.isEmpty()) {
            ownerCondition = ownerCondition.or(PM_TASK_ATTACHMENT.OWNER_TYPE.eq(PmStatus.OWNER_ACTIVITY)
                    .and(PM_TASK_ATTACHMENT.OWNER_ID.in(activityIds)));
        }
        queryWrapper.and(ownerCondition);
        queryWrapper.orderBy(PM_TASK_ATTACHMENT.CREATED.asc(), PM_TASK_ATTACHMENT.ID.asc());
        List<PmTaskAttachment> attachments = pmTaskAttachmentMapper.selectListByQuery(queryWrapper);
        if (attachments == null || attachments.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> fileIds = new LinkedHashSet<>();
        for (PmTaskAttachment attachment : attachments) {
            if (attachment != null && attachment.getFileId() != null) {
                fileIds.add(attachment.getFileId());
            }
        }
        Map<UUID, SysFile> fileById = loadSysFiles(fileIds);
        List<PmTaskAttachmentVO> result = new ArrayList<>();
        for (PmTaskAttachment attachment : attachments) {
            if (attachment != null) {
                result.add(toVo(attachment, fileById.get(attachment.getFileId())));
            }
        }
        return result;
    }

    /**
     * 受控下载前解析（{@code GET /api/pm/attachment/{attachmentId}/download}）：
     * 查 {@code pm_task_attachment}（受项目数据权限过滤，不可见/已删 → 404）→ 项目域
     * {@code pm:attachment:read}（非成员 404 / 无码 403）→ 内部身份读 {@code sys_file}（仅此端点豁免 owner-scope）。
     *
     * @param attachmentId 附件关联 ID
     * @return 下载元数据 + 文件流（调用方负责关闭流）
     */
    public PmAttachmentDownload resolveDownload(UUID attachmentId) {
        projectPermissionService.requireCurrentAccountId();
        PmTaskAttachment attachment = attachmentId == null ? null
                : pmTaskAttachmentMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK_ATTACHMENT.ID.eq(attachmentId)));
        if (attachment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件不存在");
        }
        projectPermissionService.require(attachment.getProjectId(), PmPermissionCodes.ATTACHMENT_READ);
        SysFile sysFile = findSysFile(attachment.getFileId());
        if (sysFile == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "附件文件不存在");
        }
        // 内部身份读 sys_file（仅附件受控下载/关联端点豁免 owner-scope）
        InputStream stream = SystemContext.callAsInternal(() -> fileService.download(attachment.getFileId()));
        return new PmAttachmentDownload(sysFile.getFileName(), sysFile.getMimeType(), sysFile.getFileSize(), stream);
    }

    /**
     * 读取文件原始名（内部身份读 sys_file，仅用于 attachment 活动 metadata 的 fileName；不存在返回 null）。
     *
     * @param fileId 文件 ID（sys_file.id）
     * @return 文件名或 null
     */
    public String fileNameOf(UUID fileId) {
        SysFile file = findSysFile(fileId);
        return file == null ? null : file.getFileName();
    }

    /**
     * 受控下载地址：{@code /api/pm/attachment/{attachmentId}/download}。
     *
     * @param attachmentId 附件关联 ID
     * @return 下载地址
     */
    public static String downloadUrl(UUID attachmentId) {
        return DOWNLOAD_URL_PREFIX + attachmentId + "/download";
    }

    /**
     * 附件关联实体 → VO（带文件名等文件元数据与受控 downloadUrl）。
     *
     * @param entity 附件关联实体
     * @param file   对应 sys_file（可空）
     * @return VO
     */
    public static PmTaskAttachmentVO toVo(PmTaskAttachment entity, SysFile file) {
        if (entity == null) {
            return null;
        }
        return new PmTaskAttachmentVO(entity.getId(), entity.getProjectId(), entity.getFileId(),
                entity.getOwnerType(), entity.getOwnerId(),
                file != null ? file.getFileName() : null,
                file != null ? file.getMimeType() : null,
                file != null ? file.getFileSize() : null,
                downloadUrl(entity.getId()),
                entity.getCreated(), entity.getCreatedBy(), entity.getUpdated(), entity.getUpdatedBy(),
                entity.getVersion());
    }

    // ======================= 内部辅助 =======================

    /**
     * 当前事务内落 sys_file 记录（内部身份：豁免 sys_file owner-scope 的读取；不建 sys_user_file）。
     *
     * <p><b>不在这里增减引用计数</b>（避免与 {@link #linkFiles} 的 incrementRef 重复 +1 造成存储泄漏）：
     * 新文件 {@code ref_count=0}；MD5 复用直接返回现有 {@code sys_file} 记录（不改写 ref_count）。
     * PM 附件的引用（+1）统一由 {@link #linkFiles} 写 {@code pm_task_attachment} 时调用
     * {@code FileService.incrementRef} 维护。</p>
     */
    private SysFile persistSysFile(PendingUpload pending) {
        SysFile persisted = SystemContext.callAsInternal(() -> {
            if (pending.existingFile() != null) {
                // MD5 复用：复用现有 sys_file 记录（ref_count 由 linkFiles 的唯一 incrementRef 维护）
                SysFile current = sysFileMapper.selectOneById(pending.existingFile().getId());
                return current != null ? current : pending.existingFile();
            }
            SysFile sysFile = new SysFile();
            sysFile.setFileName(pending.originalName());
            sysFile.setFilePath(pending.relativePath());
            sysFile.setFileSize(pending.fileSize());
            sysFile.setFileMd5(pending.md5());
            sysFile.setMimeType(pending.mimeType());
            sysFile.setExtension(pending.extension());
            sysFile.setStorageConfigId(pending.config().getId());
            sysFile.setUrl(pending.url() != null ? pending.url() : pending.relativePath());
            // 新文件初始 ref_count=0：PM 附件的引用由 linkFiles 的 incrementRef 唯一维护（每条关联 +1）
            sysFile.setRefCount(0);
            sysFile.setIsPublic(false);
            sysFileMapper.insert(sysFile);
            return sysFile;
        });
        if (persisted == null || persisted.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "文件记录保存失败");
        }
        return persisted;
    }

    /** 内部身份读 sys_file（仅 PM 附件关联/受控下载端点豁免 owner-scope）。 */
    private SysFile findSysFile(UUID fileId) {
        if (fileId == null) {
            return null;
        }
        return callInternal(() -> sysFileMapper.selectOneById(fileId));
    }

    /** 批量读 sys_file（内部身份豁免 owner-scope）；返回 fileId → SysFile。 */
    private Map<UUID, SysFile> loadSysFiles(Set<UUID> fileIds) {
        Map<UUID, SysFile> result = new HashMap<>();
        if (fileIds == null || fileIds.isEmpty()) {
            return result;
        }
        List<SysFile> files = callInternal(() -> sysFileMapper.selectListByQuery(QueryWrapper.create()
                .where(SYS_FILE.ID.in(fileIds))));
        if (files != null) {
            for (SysFile file : files) {
                if (file != null && file.getId() != null) {
                    result.put(file.getId(), file);
                }
            }
        }
        return result;
    }

    private static <T> T callInternal(Supplier<T> supplier) {
        return SystemContext.callAsInternal(supplier);
    }

    /** 校验挂载的任务属于该项目（不可见/已删/不同项目 → 404）。 */
    private void requireTaskInProject(UUID taskId, UUID projectId) {
        PmTask task = taskId == null ? null : pmTaskMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_TASK.ID.eq(taskId)));
        if (task == null || !projectId.equals(task.getProjectId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "任务不存在");
        }
    }

    /** 补偿删除本次新上传的对象存储文件（MD5 复用已有对象不碰；失败只告警）。 */
    private void compensateUpload(PendingUpload pending) {
        if (pending == null || !pending.uploaded() || pending.config() == null) {
            return;
        }
        try {
            Map<String, FileStorage> storageMap = new HashMap<>();
            if (storageList != null) {
                for (FileStorage storage : storageList) {
                    storageMap.put(storage.storageType(), storage);
                }
            }
            FileStorage storage = storageMap.get(pending.config().getStorageType());
            if (storage != null) {
                storage.delete(pending.relativePath(), pending.config());
                log.warn("[PM] 上传失败补偿删除对象存储文件: path={}", pending.relativePath());
            }
        } catch (RuntimeException e) {
            log.error("[PM] 补偿删除已上传对象失败: path={}", pending.relativePath(), e);
        }
    }

    /** 受控下载解析结果：文件元数据 + 文件流（调用方负责关闭 stream）。 */
    public record PmAttachmentDownload(String fileName, String mimeType, Long fileSize, InputStream stream) {
    }
}
