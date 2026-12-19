package com.ruanzh.file.entity.vo;
import java.util.UUID;

import com.ruanzh.file.entity.SysFile;
import lombok.Data;

@Data
public class FileUploadVO {
    private UUID fileId;
    private String fileName;
    private Long fileSize;
    private String mimeType;
    private String extension;
    private String url;
    private String fileMd5;

    /** 由文件实体转换为上传响应，供编排层与事务层复用。 */
    public static FileUploadVO from(SysFile file) {
        FileUploadVO vo = new FileUploadVO();
        vo.setFileId(file.getId());
        vo.setFileName(file.getFileName());
        vo.setFileSize(file.getFileSize());
        vo.setMimeType(file.getMimeType());
        vo.setExtension(file.getExtension());
        vo.setUrl(file.getUrl());
        vo.setFileMd5(file.getFileMd5());
        return vo;
    }
}
