package com.ruanzh.file.service;

import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.entity.vo.FileUploadVO;
import com.ruanzh.file.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文件上传应用编排层。
 * <p>
 * 两阶段：先在事务外完成对象存储上传（网络 I/O），再把整批 DB 记录交给
 * {@link FileUploadTxService} 在单个事务内落库；任一环节失败时补偿删除已上传的对象，
 * 避免永久孤儿文件。Controller 只做参数绑定与调用，事务注解不再出现在 Web 层。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileOrchestrationService {

    private final FileService fileService;
    private final FileUploadTxService fileUploadTxService;
    private final List<FileStorage> storageList;

    /** 单文件上传：与批量共用同一条两阶段链路，避免行为分叉。 */
    public FileUploadVO upload(MultipartFile file, UUID configId, UUID folderId, UUID userId) {
        return uploadBatch(List.of(file), configId, folderId, userId).get(0);
    }

    /**
     * 批量上传：所有文件先在事务外上传到对象存储，再一次性进入事务写库。
     * 整批共用一个事务，不会出现部分成功；DB 失败时补偿删除本批已上传的对象。
     */
    public List<FileUploadVO> uploadBatch(List<MultipartFile> files, UUID configId,
                                          UUID folderId, UUID userId) {
        List<PendingUpload> pending = new ArrayList<>(files.size());
        try {
            for (MultipartFile file : files) {
                pending.add(fileService.prepareUpload(file, configId, null));
            }
            return fileUploadTxService.persistAndBind(pending, userId, folderId);
        } catch (Exception e) {
            compensate(pending);
            throw e;
        }
    }

    /** 事务失败后的补偿：只删本批确实新上传的对象，MD5 复用对象不碰。 */
    private void compensate(List<PendingUpload> pending) {
        Map<String, FileStorage> storageMap = storageList.stream()
                .collect(Collectors.toMap(FileStorage::storageType, Function.identity()));
        for (PendingUpload item : pending) {
            if (!item.uploaded()) {
                continue;
            }
            try {
                FileStorage storage = storageMap.get(item.config().getStorageType());
                if (storage != null) {
                    storage.delete(item.relativePath(), item.config());
                    log.warn("补偿删除已上传对象: path={}", item.relativePath());
                }
            } catch (Exception ex) {
                log.error("补偿删除已上传对象失败: path={}", item.relativePath(), ex);
            }
        }
    }
}
