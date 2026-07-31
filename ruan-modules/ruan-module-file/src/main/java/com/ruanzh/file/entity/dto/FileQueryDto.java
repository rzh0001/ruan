package com.ruanzh.file.entity.dto;

import lombok.Data;

@Data
public class FileQueryDto {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String fileName;
    private String mimeType;
    private String extension;
    private Long storageConfigId;
    private String startDate;
    private String endDate;
}
