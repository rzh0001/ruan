package com.ruanzh.sys.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import com.ruanzh.sys.entity.SysDataPermission;

/**
 * SysDataPermissionUpdateDto 数据权限更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDataPermissionUpdateDto(
        /* ID */
        @NotNull
        @Schema(description = "ID")
        UUID id,
        /* 账户ID */
        @NotNull
        @Schema(description = "账户ID")
        UUID accountId,
        /* 数据类型（如：order, task等） */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "数据类型（如：order, task等）")
        String dataType,
        /* 数据ID */
        @NotNull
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
    public SysDataPermission toEntity() {
        SysDataPermission entity = new SysDataPermission();
        entity.setId(id());
        entity.setAccountId(accountId());
        entity.setDataType(dataType());
        entity.setDataId(dataId());
        entity.setPermissionType(permissionType());
        entity.setAssignedBy(assignedBy());
        entity.setAssignedTime(assignedTime());
        entity.setExpireTime(expireTime());
        entity.setStatus(status());
        return entity;
    }
}