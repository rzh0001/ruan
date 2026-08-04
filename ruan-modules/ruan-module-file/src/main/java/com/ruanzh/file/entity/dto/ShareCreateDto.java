package com.ruanzh.file.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 创建分享请求 DTO
 */
@Data
@Schema(description = "创建分享请求")
public class ShareCreateDto {

    @NotNull(message = "文件ID不能为空")
    @Schema(description = "文件ID")
    private UUID fileId;

    @Schema(description = "分享类型：1公开 2密码访问")
    private Integer shareType = 1;

    @Schema(description = "访问密码")
    private String password;

    @Schema(description = "过期时间")
    private LocalDateTime expireAt;

    @Schema(description = "下载次数限制（0=不限）")
    private Integer downloadLimit = 0;

    @Schema(description = "分享备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
