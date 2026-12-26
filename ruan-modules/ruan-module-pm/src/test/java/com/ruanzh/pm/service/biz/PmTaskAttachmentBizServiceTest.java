package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.FileService;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PmTaskAttachmentBizService} 单测（Mockito，不连 DB）：§6.6 上传与受控下载端点：
 * <ul>
 *     <li>{@code POST /api/pm/upload}：必带 projectId + 项目成员；复用 FileService.prepareUpload；落 sys_file
 *         （MD5 复用 refCount+1 / 新文件 insert，均不建 sys_user_file）；可选 owner（task|standard）挂
 *         pm_task_attachment + incrementRef + operation=attachment 活动；参数错误 400；上传失败补偿已传对象；</li>
 *     <li>{@code GET /api/pm/attachment/{attachmentId}/download}：先查附件（受项目数据权限过滤 404）→
 *         pm:attachment:read（403/404）→ 内部身份读 sys_file（豁免 owner-scope）→ 返回元数据 + 流；</li>
 *     <li>linkFiles：幂等（同 owner+file 复用不重复 incrementRef）；文件不存在 400；listByTask 按 task/standard/activity
 *         收齐附件并给受控 downloadUrl。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PmTaskAttachmentBizServiceTest {

    @Mock
    private PmTaskAttachmentService pmTaskAttachmentService;
    @Mock
    private PmTaskAttachmentMapper pmTaskAttachmentMapper;
    @Mock
    private PmTaskMapper pmTaskMapper;
    @Mock
    private PmTaskStandardMapper pmTaskStandardMapper;
    @Mock
    private FileService fileService;
    @Mock
    private SysFileMapper sysFileMapper;
    @Mock
    private ProjectPermissionService projectPermissionService;
    @Mock
    private PmTaskActivityLog pmTaskActivityLog;

    private PmTaskAttachmentBizService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID standardId = UUID.randomUUID();
    private final UUID attachmentId = UUID.randomUUID();
    private final UUID fileId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PmTaskAttachmentBizService(pmTaskAttachmentService, pmTaskAttachmentMapper, pmTaskMapper,
                pmTaskStandardMapper, fileService, sysFileMapper, projectPermissionService, pmTaskActivityLog,
                List.of());
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(UUID.randomUUID());
        when(projectPermissionService.permissionsOf(any(), any())).thenReturn(java.util.Set.of("pm:attachment:upload"));
    }

    private PmTask task() {
        PmTask t = new PmTask();
        t.setId(taskId);
        t.setProjectId(projectId);
        t.setVersion(0L);
        return t;
    }

    private SysFile sysFile(UUID id, String name) {
        SysFile f = new SysFile();
        f.setId(id);
        f.setFileName(name);
        f.setMimeType("image/png");
        f.setFileSize(10L);
        f.setRefCount(1);
        return f;
    }

    private PendingUpload pending(String name, SysFile existing) {
        SysFileConfig config = new SysFileConfig();
        config.setId(UUID.randomUUID());
        config.setStorageType("local");
        if (existing != null) {
            return new PendingUpload(name, "/x/" + name, "image/png", 10L, "md5", "png", config, "/x/" + name,
                    existing, false);
        }
        return new PendingUpload(name, "/x/" + name, "image/png", 10L, "md5", "png", config, "/x/" + name,
                null, true);
    }

    private MultipartFile upload() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("shot.png");
        return file;
    }

    // ==================== POST /api/pm/upload ====================

    @Test
    void upload_fileOnly_persistsSysFile_returnsFileId_withoutAttachment() {
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", null));
        doAnswer(inv -> {
            ((SysFile) inv.getArgument(0)).setId(fileId);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));

        PmUploadVO vo = service.upload(projectId, null, null, upload());

        assertEquals(fileId, vo.fileId());
        assertEquals("shot.png", vo.fileName());
        assertNull(vo.attachmentId());
        assertNull(vo.downloadUrl());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.ATTACHMENT_UPLOAD);
        ArgumentCaptor<SysFile> captor = ArgumentCaptor.forClass(SysFile.class);
        verify(sysFileMapper).insert(captor.capture());
        assertEquals("shot.png", captor.getValue().getFileName());
        assertEquals(0, captor.getValue().getRefCount(), "新文件初始 ref_count=0（由 linkFiles incrementRef 唯一 +1）");
        assertEquals(false, captor.getValue().getIsPublic());
        verify(pmTaskAttachmentService, never()).save(any(PmTaskAttachment.class));
        verify(pmTaskActivityLog, never()).append(any(), any(), any(), any(), any(), any(), any());
        verify(fileService, never()).incrementRef(any());
    }

    @Test
    void upload_withOwnerTask_createsAttachment_incrementRef_andAttachmentActivity() {
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", null));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        doAnswer(inv -> {
            ((SysFile) inv.getArgument(0)).setId(fileId);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));
        when(sysFileMapper.selectOneById(fileId)).thenReturn(sysFile(fileId, "shot.png"));
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));

        PmUploadVO vo = service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload());

        assertEquals(attachmentId, vo.attachmentId());
        assertEquals(PmStatus.OWNER_TASK, vo.ownerType());
        assertEquals(taskId, vo.ownerId());
        assertEquals("/api/pm/attachment/" + attachmentId + "/download", vo.downloadUrl());
        ArgumentCaptor<PmTaskAttachment> captor = ArgumentCaptor.forClass(PmTaskAttachment.class);
        verify(pmTaskAttachmentService).save(captor.capture());
        assertEquals(projectId, captor.getValue().getProjectId());
        assertEquals(fileId, captor.getValue().getFileId());
        assertEquals(PmStatus.OWNER_TASK, captor.getValue().getOwnerType());
        assertEquals(taskId, captor.getValue().getOwnerId());
        verify(fileService).incrementRef(fileId);
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_ATTACHMENT), eq(null),
                eq(PmTaskActivityLog.attachmentMetadata(PmStatus.OWNER_TASK, taskId, "shot.png")), eq(null), eq(null));
    }

    @Test
    void upload_withOwnerStandard_resolvesTaskIdFromStandard() {
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", null));
        PmTaskStandard standard = new PmTaskStandard();
        standard.setId(standardId);
        standard.setProjectId(projectId);
        standard.setTaskId(taskId);
        when(pmTaskStandardMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(standard);
        doAnswer(inv -> {
            ((SysFile) inv.getArgument(0)).setId(fileId);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));
        when(sysFileMapper.selectOneById(fileId)).thenReturn(sysFile(fileId, "shot.png"));
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));

        PmUploadVO vo = service.upload(projectId, PmStatus.OWNER_STANDARD, standardId, upload());

        assertEquals(attachmentId, vo.attachmentId());
        ArgumentCaptor<PmTaskAttachment> captor = ArgumentCaptor.forClass(PmTaskAttachment.class);
        verify(pmTaskAttachmentService).save(captor.capture());
        assertEquals(PmStatus.OWNER_STANDARD, captor.getValue().getOwnerType());
        assertEquals(standardId, captor.getValue().getOwnerId());
        // attachment 活动挂在标准所属任务上
        verify(pmTaskActivityLog).append(eq(taskId), eq(projectId), eq(PmStatus.OP_ATTACHMENT), eq(null),
                eq(PmTaskActivityLog.attachmentMetadata(PmStatus.OWNER_STANDARD, standardId, "shot.png")),
                eq(null), eq(null));
    }

    @Test
    void upload_md5Dedup_reusesExistingSysFile_refCountUnchanged_andNoInsert() {
        SysFile existing = sysFile(fileId, "shot.png");
        existing.setRefCount(3);
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", existing));
        when(sysFileMapper.selectOneById(fileId)).thenReturn(existing);

        PmUploadVO vo = service.upload(projectId, null, null, upload());

        assertEquals(fileId, vo.fileId());
        assertEquals(3, existing.getRefCount(), "MD5 复用不在此处改 ref_count（无挂载上传不产生 PM 引用）");
        verify(sysFileMapper, never()).update(any(SysFile.class));
        verify(sysFileMapper, never()).insert(any(SysFile.class));
        verify(fileService, never()).incrementRef(any());
    }

    // ============ 阻断-1 修复：四种情形最终 ref_count（linkFiles 为唯一 +1 来源） ============

    /** 内存 sys_file 存储 + 真实语义的 incrementRef（把 incrementRef 行为映射到同一 SysFile 实例）。 */
    @Test
    void upload_newFile_withOwner_finalRefCountIsOne() {
        java.util.Map<UUID, SysFile> db = new java.util.HashMap<>();
        java.util.List<Integer> insertRefCounts = new java.util.ArrayList<>();
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", null));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        doAnswer(inv -> {
            SysFile f = inv.getArgument(0);
            insertRefCounts.add(f.getRefCount());
            f.setId(fileId);
            db.put(fileId, f);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));
        when(sysFileMapper.selectOneById(fileId)).thenAnswer(inv -> db.get(fileId));
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));
        doAnswer(inv -> {
            SysFile f = db.get(inv.<UUID>getArgument(0));
            f.setRefCount((f.getRefCount() == null ? 0 : f.getRefCount()) + 1);
            return null;
        }).when(fileService).incrementRef(any());

        service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload());

        assertEquals(java.util.List.of(0), insertRefCounts, "insert 时 ref_count=0（persistSysFile 不加计数）");
        assertEquals(1, db.get(fileId).getRefCount(), "新文件 + 挂载 → 最终 ref_count=1（只 +1，不是 +2）");
        verify(fileService, org.mockito.Mockito.times(1)).incrementRef(fileId);
        verify(sysFileMapper, never()).update(any(SysFile.class));
    }

    @Test
    void upload_md5Existing_withOwner_finalRefCountIncrementsByOne() {
        java.util.Map<UUID, SysFile> db = new java.util.HashMap<>();
        SysFile existing = sysFile(fileId, "shot.png");
        existing.setRefCount(3);
        db.put(fileId, existing);
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", existing));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        when(sysFileMapper.selectOneById(fileId)).thenAnswer(inv -> db.get(fileId));
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));
        doAnswer(inv -> {
            SysFile f = db.get(inv.<UUID>getArgument(0));
            f.setRefCount((f.getRefCount() == null ? 0 : f.getRefCount()) + 1);
            return null;
        }).when(fileService).incrementRef(any());

        service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload());

        assertEquals(4, db.get(fileId).getRefCount(), "MD5 复用 + 挂载 → 相对上传前只 +1（3 → 4）");
        verify(fileService, org.mockito.Mockito.times(1)).incrementRef(fileId);
        verify(sysFileMapper, never()).update(any(SysFile.class));
        verify(sysFileMapper, never()).insert(any(SysFile.class));
    }

    @Test
    void upload_newFile_noOwner_finalRefCountStaysZero() {
        java.util.Map<UUID, SysFile> db = new java.util.HashMap<>();
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", null));
        doAnswer(inv -> {
            SysFile f = inv.getArgument(0);
            f.setId(fileId);
            db.put(fileId, f);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));

        service.upload(projectId, null, null, upload());

        assertEquals(0, db.get(fileId).getRefCount(), "新文件无挂载 → 不产生 PM 引用，ref_count 保持 0");
        verify(fileService, never()).incrementRef(any());
        verify(sysFileMapper, never()).update(any(SysFile.class));
    }

    @Test
    void upload_md5Existing_noOwner_finalRefCountUnchanged() {
        SysFile existing = sysFile(fileId, "shot.png");
        existing.setRefCount(3);
        when(fileService.prepareUpload(any(), any(), any())).thenReturn(pending("shot.png", existing));
        when(sysFileMapper.selectOneById(fileId)).thenReturn(existing);

        service.upload(projectId, null, null, upload());

        assertEquals(3, existing.getRefCount(), "MD5 复用无挂载 → ref_count 不变（+0）");
        verify(fileService, never()).incrementRef(any());
        verify(sysFileMapper, never()).update(any(SysFile.class));
        verify(sysFileMapper, never()).insert(any(SysFile.class));
    }

    @Test
    void upload_sameOwnerFileTwice_idempotentAttach_onlyIncrementRefOnce() {
        java.util.Map<UUID, SysFile> db = new java.util.HashMap<>();
        // 第一次是新建文件；第二次同 MD5 命中（pending.existingFile 非空 → 复用同一 sys_file 记录）
        when(fileService.prepareUpload(any(), any(), any()))
                .thenAnswer(inv -> pending("shot.png", db.get(fileId)));
        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(task());
        doAnswer(inv -> {
            SysFile f = inv.getArgument(0);
            f.setId(fileId);
            db.put(fileId, f);
            return 1;
        }).when(sysFileMapper).insert(any(SysFile.class));
        when(sysFileMapper.selectOneById(fileId)).thenAnswer(inv -> db.get(fileId));
        PmTaskAttachment existingAttachment = new PmTaskAttachment();
        existingAttachment.setId(attachmentId);
        existingAttachment.setFileId(fileId);
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class)))
                .thenReturn(null)   // 第一次挂载：不存在
                .thenReturn(existingAttachment); // 第二次：已存在 → 幂等复用
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));
        doAnswer(inv -> {
            SysFile f = db.get(inv.<UUID>getArgument(0));
            f.setRefCount((f.getRefCount() == null ? 0 : f.getRefCount()) + 1);
            return null;
        }).when(fileService).incrementRef(any());

        service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload());
        service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload());

        assertEquals(1, db.get(fileId).getRefCount(), "同 owner+file 重复挂载幂等：只 incrementRef 一次（ref_count=1）");
        verify(fileService, org.mockito.Mockito.times(1)).incrementRef(fileId);
        verify(pmTaskAttachmentService, org.mockito.Mockito.times(1)).save(any(PmTaskAttachment.class));
    }

    @Test
    void upload_invalidParams400_andNotMember404() {
        BusinessException exEmpty = assertThrows(BusinessException.class,
                () -> service.upload(projectId, null, null, null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exEmpty.getCode());

        BusinessException exHalf = assertThrows(BusinessException.class,
                () -> service.upload(projectId, PmStatus.OWNER_TASK, null, upload()));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exHalf.getCode());

        BusinessException exType = assertThrows(BusinessException.class,
                () -> service.upload(projectId, "activity", taskId, upload()));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), exType.getCode());

        when(pmTaskMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException exOwner = assertThrows(BusinessException.class,
                () -> service.upload(projectId, PmStatus.OWNER_TASK, taskId, upload()));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exOwner.getCode());

        org.mockito.Mockito.doThrow(new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.ATTACHMENT_UPLOAD);
        BusinessException exProject = assertThrows(BusinessException.class,
                () -> service.upload(projectId, null, null, upload()));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exProject.getCode(), "非项目成员（含非成员 superAdmin）→ 404");
        verify(fileService, never()).prepareUpload(any(), any(), any());
    }

    @Test
    void upload_deniedPermission_stopsBeforePrepareUpload_andNullProjectId404() {
        org.mockito.Mockito.doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:attachment:upload"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.ATTACHMENT_UPLOAD);
        BusinessException ex403 = assertThrows(BusinessException.class,
                () -> service.upload(projectId, null, null, upload()));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());
        verify(fileService, never()).prepareUpload(any(), any(), any());
        verify(sysFileMapper, never()).insert(any(SysFile.class));
        verify(pmTaskAttachmentService, never()).save(any(PmTaskAttachment.class));
        verify(pmTaskActivityLog, never()).append(any(), any(), any(), any(), any(), any(), any());

        BusinessException exNullProject = assertThrows(BusinessException.class,
                () -> service.upload(null, null, null, upload()));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exNullProject.getCode(), "Service 内 projectId 为 null 维持原 404 语义");
    }

    // ==================== linkFiles ====================

    @Test
    void linkFiles_createsAttachmentRow_andIncrementRef_duplicateIsIdempotent() {
        SysFile file = sysFile(fileId, "shot.png");
        when(sysFileMapper.selectOneById(fileId)).thenReturn(file);
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        doAnswer(inv -> {
            ((PmTaskAttachment) inv.getArgument(0)).setId(attachmentId);
            return true;
        }).when(pmTaskAttachmentService).save(any(PmTaskAttachment.class));

        List<PmTaskAttachment> rows = service.linkFiles(projectId, PmStatus.OWNER_ACTIVITY, attachmentId,
                List.of(fileId, fileId));

        assertEquals(1, rows.size());
        assertEquals(attachmentId, rows.get(0).getId());
        assertEquals(PmStatus.OWNER_ACTIVITY, rows.get(0).getOwnerType());
        assertEquals(attachmentId, rows.get(0).getOwnerId());
        verify(pmTaskAttachmentService, org.mockito.Mockito.times(1)).save(any(PmTaskAttachment.class));
        verify(fileService, org.mockito.Mockito.times(1)).incrementRef(fileId);

        // 已存在（重复挂载）→ 复用，不再 save / incrementRef
        PmTaskAttachment existing = new PmTaskAttachment();
        existing.setId(UUID.randomUUID());
        existing.setFileId(fileId);
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        List<PmTaskAttachment> again = service.linkFiles(projectId, PmStatus.OWNER_ACTIVITY, attachmentId,
                List.of(fileId));
        assertEquals(existing.getId(), again.get(0).getId());
        verify(pmTaskAttachmentService, org.mockito.Mockito.times(1)).save(any(PmTaskAttachment.class));
        verify(fileService, org.mockito.Mockito.times(1)).incrementRef(fileId);
    }

    @Test
    void linkFiles_missingFile400_andEmptyListReturnsEmpty() {
        when(sysFileMapper.selectOneById(fileId)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.linkFiles(projectId, PmStatus.OWNER_ACTIVITY, attachmentId, List.of(fileId)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("附件文件不存在"), ex.getMessage());
        verify(fileService, never()).incrementRef(any());

        assertTrue(service.linkFiles(projectId, PmStatus.OWNER_ACTIVITY, attachmentId, List.of()).isEmpty());
    }

    // ==================== GET /api/pm/attachment/{attachmentId}/download ====================

    @Test
    void resolveDownload_success_readsSysFileInternally_andReturnsMetaAndStream() {
        PmTaskAttachment att = new PmTaskAttachment();
        att.setId(attachmentId);
        att.setProjectId(projectId);
        att.setFileId(fileId);
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(att);
        when(sysFileMapper.selectOneById(fileId)).thenReturn(sysFile(fileId, "shot.png"));
        InputStream stream = new ByteArrayInputStream("abc".getBytes());
        when(fileService.download(fileId)).thenReturn(stream);

        PmTaskAttachmentBizService.PmAttachmentDownload dl = service.resolveDownload(attachmentId);

        assertEquals("shot.png", dl.fileName());
        assertEquals("image/png", dl.mimeType());
        assertEquals(10L, dl.fileSize());
        assertEquals(stream, dl.stream());
        verify(projectPermissionService).require(projectId, PmPermissionCodes.ATTACHMENT_READ);
    }

    @Test
    void resolveDownload_notFound404_permission403_orFileMissing404() {
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        BusinessException ex404 = assertThrows(BusinessException.class, () -> service.resolveDownload(attachmentId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex404.getCode());

        PmTaskAttachment att = new PmTaskAttachment();
        att.setId(attachmentId);
        att.setProjectId(projectId);
        att.setFileId(fileId);
        when(pmTaskAttachmentMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(att);
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: pm:attachment:read"))
                .when(projectPermissionService).require(projectId, PmPermissionCodes.ATTACHMENT_READ);
        BusinessException ex403 = assertThrows(BusinessException.class, () -> service.resolveDownload(attachmentId));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex403.getCode());

        org.mockito.Mockito.reset(projectPermissionService);
        when(projectPermissionService.requireCurrentAccountId()).thenReturn(UUID.randomUUID());
        when(sysFileMapper.selectOneById(fileId)).thenReturn(null);
        BusinessException exFile = assertThrows(BusinessException.class, () -> service.resolveDownload(attachmentId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), exFile.getCode());
        verify(fileService, never()).download(any());
    }

    // ==================== listByTask / toVo ====================

    @Test
    void listByTask_collectsTaskStandardAndActivityAttachments_withDownloadUrl() {
        PmTaskAttachment a1 = new PmTaskAttachment();
        a1.setId(UUID.randomUUID());
        a1.setProjectId(projectId);
        a1.setFileId(fileId);
        a1.setOwnerType(PmStatus.OWNER_TASK);
        a1.setOwnerId(taskId);
        when(pmTaskAttachmentMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(a1));
        when(sysFileMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(sysFile(fileId, "shot.png")));

        List<PmTaskAttachmentVO> list = service.listByTask(task(), List.of(standardId), List.of(UUID.randomUUID()));

        assertEquals(1, list.size());
        assertEquals(a1.getId(), list.get(0).id());
        assertEquals(fileId, list.get(0).fileId());
        assertEquals("shot.png", list.get(0).fileName());
        assertEquals("/api/pm/attachment/" + a1.getId() + "/download", list.get(0).downloadUrl());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(pmTaskAttachmentMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        assertTrue(sql.contains("`project_id` =") && sql.contains("`owner_type` =")
                && sql.contains("`owner_id` ="), "按 project 过滤 + owner 归属条件: " + sql);
    }

    @Test
    void fileNameOf_readsSysFileInternally_andToVoExposesNoDeletedFields() {
        when(sysFileMapper.selectOneById(fileId)).thenReturn(sysFile(fileId, "shot.png"));
        assertEquals("shot.png", service.fileNameOf(fileId));
        PmTaskAttachment att = new PmTaskAttachment();
        att.setId(attachmentId);
        PmTaskAttachmentVO vo = PmTaskAttachmentBizService.toVo(att, sysFile(fileId, "shot.png"));
        assertNotNull(vo);
        assertEquals("/api/pm/attachment/" + attachmentId + "/download", vo.downloadUrl());
        assertEquals("shot.png", vo.fileName());
    }
}
