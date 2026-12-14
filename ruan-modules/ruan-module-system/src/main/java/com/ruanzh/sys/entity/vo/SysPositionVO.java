package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysPositionVO 职位表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysPositionVO 职位表视图对象")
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
        /* 职位归属部门ID */
        @Schema(description = "职位归属部门ID")
        UUID deptId,
        /* 职位归属部门名称 */
        @Schema(description = "职位归属部门名称")
        String deptName,
        /* 职位携带的数据权限范围 */
        @Schema(description = "职位携带的数据权限范围")
        Integer dataScope,
        /* 职位描述 */
        @Schema(description = "职位描述")
        String description,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,
        /* 创建时间 */
        @Schema(description = "创建时间")
        LocalDateTime created,
        /* 更新时间 */
        @Schema(description = "更新时间")
        LocalDateTime updated,
        /* 乐观锁版本 */
        @Schema(description = "乐观锁版本")
        Long version
) {
}
