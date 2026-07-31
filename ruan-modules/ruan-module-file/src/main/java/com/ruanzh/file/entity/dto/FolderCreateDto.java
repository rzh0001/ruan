package com.ruanzh.file.entity.dto;

import lombok.Data;

@Data
public class FolderCreateDto {
    private String name;
    private Long parentId;
}
