package com.ruanzh.file.service;

import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.entity.vo.FileUploadVO;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.impl.SysUserFileServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 上传事务边界：只做 DB 写入（文件记录 + 用户文件关联），整批共用一个事务。
 * <p>对象存储上传已由 FileServiceImpl.prepareUpload 在事务外完成；本类由编排层通过
 * Spring 代理调用，避免自身调用导致 @Transactional 失效。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class FileUploadTxService {

    private final SysFileMapper sysFileMapper;
    private final SysUserFileServiceImpl userFileService;

    @Transactional(rollbackFor = Exception.class)
    public List<FileUploadVO> persistAndBind(List<PendingUpload> uploads, UUID userId, UUID folderId) {
        List<FileUploadVO> result = new ArrayList<>(uploads.size());
        for (PendingUpload pending : uploads) {
            SysFile file;
            if (pending.existingFile() != null) {
                // MD5 复用：与旧逻辑一致，先增加引用，再由 addUserFile 关联用户
                SysFile current = sysFileMapper.selectOneById(pending.existingFile().getId());
                if (current != null) {
                    current.setRefCount(current.getRefCount() + 1);
                    sysFileMapper.update(current);
                    file = current;
                } else {
                    file = pending.existingFile();
                }
            } else {
                file = new SysFile();
                file.setFileName(pending.originalName());
                file.setFilePath(pending.relativePath());
                file.setFileSize(pending.fileSize());
                file.setFileMd5(pending.md5());
                file.setMimeType(pending.mimeType());
                file.setExtension(pending.extension());
                file.setStorageConfigId(pending.config().getId());
                file.setUrl(pending.url() != null ? pending.url() : pending.relativePath());
                file.setRefCount(1);
                file.setIsPublic(false);
                sysFileMapper.insert(file);
            }
            userFileService.addUserFile(userId, file.getId(), folderId, pending.originalName());
            result.add(FileUploadVO.from(file));
        }
        return result;
    }
}
