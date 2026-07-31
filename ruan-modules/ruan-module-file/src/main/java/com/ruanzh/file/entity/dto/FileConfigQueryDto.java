package com.ruanzh.file.entity.dto;

import lombok.Data;

@Data
public class FileConfigQueryDto {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String configName;
    private String storageType;
    private Integer status;
}
