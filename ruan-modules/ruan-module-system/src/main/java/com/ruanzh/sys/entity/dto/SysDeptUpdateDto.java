package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


/**
 * SysDeptUpdateDto 部门更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDeptUpdateDto(
        /* 部门ID */
        @NotNull
        @Schema(description = "部门ID")
        Long id,
        /* 部门名称 */
        @NotBlank
        @Size(max = 50)
        @Schema(description = "部门名称")
        String deptName,
        /* 父部门ID，0表示顶级部门 */
        @Schema(description = "父部门ID，0表示顶级部门")
        Long parentId,
        /* 部门编码 */
        @Size(max = 50)
        @Schema(description = "部门编码")
        String deptCode,
        /* 部门层级，1为顶级 */
        @Schema(description = "部门层级，1为顶级")
        Integer deptLevel,
        /* 部门路径，如：1,2,3 */
        @Size(max = 500)
        @Schema(description = "部门路径，如：1,2,3")
        String deptPath,
        /* 部门主管账户ID */
        @Schema(description = "部门主管账户ID")
        Long leaderAccountId,
        /* 联系电话 */
        @Size(max = 20)
        @Schema(description = "联系电话")
        String phone,
        /* 邮箱 */
        @Size(max = 50)
        @Schema(description = "邮箱")
        String email,
        /* 状态：1正常，0停用 */
        @Schema(description = "状态：1正常，0停用")
        Integer status,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder
) {
}