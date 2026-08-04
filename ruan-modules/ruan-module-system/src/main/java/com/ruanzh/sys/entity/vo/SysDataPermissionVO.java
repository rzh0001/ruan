package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * SysDataPermissionVO 数据权限视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysDataPermissionVO 数据权限视图对象")
public record SysDataPermissionVO(
    /* ID */
    @Schema(description = "ID")
    UUID id,
    /* 账户ID */
    @Schema(description = "账户ID")
    UUID accountId,
    /* 数据类型（如：order, task等） */
    @Schema(description = "数据类型（如：order, task等）")
    String dataType,
    /* 数据ID */
    @Schema(description = "数据ID")
    UUID dataId,
    /* 权限类型：1查看，2编辑，3删除 */
    @Schema(description = "权限类型：1查看，2编辑，3删除")
    Integer permissionType,
    /* 分配人ID */
    @Schema(description = "分配人ID")
    UUID assignedBy,
    /* 分配时间 */
    @Schema(description = "分配时间")
    LocalDateTime assignedTime,
    /* 过期时间 */
    @Schema(description = "过期时间")
    LocalDateTime expireTime,
    /* 状态：1有效，0无效 */
    @Schema(description = "状态：1有效，0无效")
    Integer status
) {
}