package com.ruanzh.file.service;

import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.entity.vo.FileUploadVO;
import com.ruanzh.file.storage.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 上传编排：对象上传在事务外、整批 DB 写入只有一个事务边界、失败时补偿删对象。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FileOrchestrationServiceTest {

    @Mock
    private FileService fileService;
    @Mock
    private FileUploadTxService fileUploadTxService;
    @Mock
    private FileStorage storage;

    private FileOrchestrationService service;
    private final UUID userId = UUID.randomUUID();
    private SysFileConfig config;

    @BeforeEach
    void setUp() {
        when(storage.storageType()).thenReturn("minio");
        service = new FileOrchestrationService(fileService, fileUploadTxService, List.of(storage));
        config = new SysFileConfig();
        config.setStorageType("minio");
    }

    @Test
    void uploadBatch_usesOneTransactionalWriteForAllFiles() {
        MultipartFile first = mock(MultipartFile.class);
        MultipartFile second = mock(MultipartFile.class);
        PendingUpload p1 = pending("a.txt", "path/a.txt", true);
        PendingUpload p2 = pending("b.txt", "path/b.txt", true);
        when(fileService.prepareUpload(first, null, null)).thenReturn(p1);
        when(fileService.prepareUpload(second, null, null)).thenReturn(p2);
        List<FileUploadVO> expected = List.of(new FileUploadVO(), new FileUploadVO());
        when(fileUploadTxService.persistAndBind(List.of(p1, p2), userId, null)).thenReturn(expected);

        List<FileUploadVO> result = service.uploadBatch(List.of(first, second), null, null, userId);

        assertSame(expected, result);
        verify(fileService, times(2)).prepareUpload(any(), isNull(), isNull());
        // 整批只有一次事务写入调用，不存在 this.upload(...) 逐文件自调用
        verify(fileUploadTxService, times(1)).persistAndBind(anyList(), eq(userId), isNull());
        verify(storage, never()).delete(anyString(), any());
    }

    @Test
    void uploadBatch_compensatesNewlyUploadedObjectsOnDbFailure() {
        MultipartFile first = mock(MultipartFile.class);
        MultipartFile second = mock(MultipartFile.class);
        PendingUpload uploaded = pending("a.txt", "path/a.txt", true);
        PendingUpload reused = pending("b.txt", "path/b.txt", false);
        when(fileService.prepareUpload(first, null, null)).thenReturn(uploaded);
        when(fileService.prepareUpload(second, null, null)).thenReturn(reused);
        when(fileUploadTxService.persistAndBind(anyList(), eq(userId), isNull()))
                .thenThrow(new RuntimeException("DB 写入失败"));

        assertThrows(RuntimeException.class,
                () -> service.uploadBatch(List.of(first, second), null, null, userId));

        // 只补偿真正新上传的对象，MD5 复用的对象不能删
        verify(storage).delete("path/a.txt", config);
        verify(storage, never()).delete(eq("path/b.txt"), any());
    }

    @Test
    void upload_goesThroughSameBatchPath() {
        MultipartFile file = mock(MultipartFile.class);
        PendingUpload pending = pending("a.txt", "path/a.txt", true);
        when(fileService.prepareUpload(file, null, null)).thenReturn(pending);
        List<FileUploadVO> expected = List.of(new FileUploadVO());
        when(fileUploadTxService.persistAndBind(List.of(pending), userId, null)).thenReturn(expected);

        assertSame(expected.get(0), service.upload(file, null, null, userId));
        verify(fileUploadTxService, times(1)).persistAndBind(anyList(), eq(userId), isNull());
    }

    private PendingUpload pending(String name, String path, boolean uploaded) {
        return new PendingUpload(name, path, "text/plain", 3L, "md5", "txt",
                config, "https://cdn/" + path, null, uploaded);
    }
}
