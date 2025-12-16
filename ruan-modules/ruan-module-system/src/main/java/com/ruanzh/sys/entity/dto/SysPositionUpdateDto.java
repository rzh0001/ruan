package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysPositionUpdateDto 职位更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysPositionUpdateDto(
        /* 职位ID */
        @NotNull
        @Schema(description = "职位ID")
        Long id,
        /* 职位名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "职位名称")
        String positionName,
        /* 职位编码 */
        @Size(max = 50)
        @Schema(description = "职位编码")
        String positionCode,
        /* 职位级别，数字越大级别越高 */
        @Schema(description = "职位级别，数字越大级别越高")
        Integer positionLevel,
        /* 职位描述 */
        @Size(max = 200)
        @Schema(description = "职位描述")
        String description,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder
) {
}