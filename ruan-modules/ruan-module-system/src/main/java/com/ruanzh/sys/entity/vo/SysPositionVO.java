package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;


/**
 * SysPositionVO 职位视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysPositionVO 职位视图对象")
public record SysPositionVO(
    /* 职位ID */
    @Schema(description = "职位ID")
    UUID id,
    /* 职位名称 */
    @Schema(description = "职位名称")
    String positionName,
    /* 职位编码 */
    @Schema(description = "职位编码")
    String positionCode,
    /* 职位级别，数字越大级别越高 */
    @Schema(description = "职位级别，数字越大级别越高")
    Integer positionLevel,
    /* 职位描述 */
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