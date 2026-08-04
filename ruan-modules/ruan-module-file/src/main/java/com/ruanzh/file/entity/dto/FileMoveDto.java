package com.ruanzh.file.entity.dto;
import java.util.UUID;

import lombok.Data;

import java.util.List;

@Data
public class FileMoveDto {
    private List<UUID> fileIds;
    private UUID targetFolderId;
}
