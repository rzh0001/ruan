package com.ruanzh.file.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 分享列表查询 DTO
 */
@Data
@Schema(description = "分享列表查询")
public class ShareQueryDto {

    @Schema(description = "页码")
    private Integer pageNum = 1;

    @Schema(description = "每页大小")
    private Integer pageSize = 20;
}
