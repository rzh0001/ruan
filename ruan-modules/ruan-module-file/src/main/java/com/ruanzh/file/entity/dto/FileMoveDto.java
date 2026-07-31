package com.ruanzh.file.entity.dto;

import lombok.Data;

import java.util.List;

@Data
public class FileMoveDto {
    private List<Long> fileIds;
    private Long targetFolderId;
}
