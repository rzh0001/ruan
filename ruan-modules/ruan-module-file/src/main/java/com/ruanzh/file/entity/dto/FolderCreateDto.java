package com.ruanzh.file.entity.dto;
import java.util.UUID;

import lombok.Data;

@Data
public class FolderCreateDto {
    private String name;
    private UUID parentId;
}
