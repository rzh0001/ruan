package com.ruanzh.file.entity.dto;

import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysFileConfig;

/**
 * 一次上传准备结果：对象存储操作已完成，DB 记录尚未写入。
 * <p>网络 I/O 与事务性 DB 写入由此分离，事务失败时可凭 config/path 补偿删除远端对象。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public record PendingUpload(
        String originalName,
        String relativePath,
        String mimeType,
        long fileSize,
        String md5,
        String extension,
        SysFileConfig config,
        String url,
        SysFile existingFile,
        boolean uploaded
) {
}
