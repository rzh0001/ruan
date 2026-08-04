package com.ruanzh.file.entity.vo;
import java.util.UUID;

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
}
