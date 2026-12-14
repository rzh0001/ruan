package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysDeptVO 部门表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysDeptVO 部门表视图对象")
public record SysDeptVO(
        /* 部门ID */
        @Schema(description = "部门ID")
        UUID id,
        /* 部门名称 */
        @Schema(description = "部门名称")
        String deptName,
        /* 父部门ID，0表示顶级部门 */
        @Schema(description = "父部门ID，0表示顶级部门")
        UUID parentId,
        /* 父部门名称 */
        @Schema(description = "父部门名称")
        String parentName,
        /* 部门编码 */
        @Schema(description = "部门编码")
        String deptCode,
        /* 部门层级，1为顶级 */
        @Schema(description = "部门层级，1为顶级")
        Integer deptLevel,
        /* 部门路径，如：1,2,3 */
        @Schema(description = "部门路径，如：1,2,3")
        String deptPath,
        /* 部门主管账户ID */
        @Schema(description = "部门主管账户ID")
        UUID leaderAccountId,
        /* 部门主管名称 */
        @Schema(description = "部门主管名称")
        String leaderName,
        /* 联系电话 */
        @Schema(description = "联系电话")
        String phone,
        /* 邮箱 */
        @Schema(description = "邮箱")
        String email,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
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
