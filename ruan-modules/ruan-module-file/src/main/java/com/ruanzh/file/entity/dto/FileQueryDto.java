package com.ruanzh.file.entity.dto;
import java.util.UUID;

import lombok.Data;

@Data
public class FileQueryDto {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String fileName;
    private String mimeType;
    private String extension;
    private UUID storageConfigId;
    private String startDate;
    private String endDate;
}
