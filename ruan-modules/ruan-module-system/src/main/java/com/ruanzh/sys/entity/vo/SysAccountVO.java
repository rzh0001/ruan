package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysAccountVO 账户视图对象
 * <p>
 * 仅暴露前端展示所需字段，显式排除 password、pwdUpdateTime、
 * activationToken、createdBy、updatedBy 等敏感/冗余字段。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysAccountVO 账户视图对象")
public record SysAccountVO(
        /* 主键 */
        @Schema(description = "主键")
        UUID id,
        /* 登录账号 */
        @Schema(description = "登录账号")
        String loginName,
        /* 账户类型 */
        @Schema(description = "账户类型")
        Integer accountType,
        /* 昵称 */
        @Schema(description = "昵称")
        String nickname,
        /* 手机电话 */
        @Schema(description = "手机电话")
        String mobile,
        /* 邮件 */
        @Schema(description = "邮件")
        String email,
        /* 账户头像 */
        @Schema(description = "账户头像")
        String avatar,
        /* 数据权限类型 */
        @Schema(description = "数据权限类型")
        Integer dataScope,
        /* 数据状态 */
        @Schema(description = "数据状态")
        Integer status,
        /* 备注 */
        @Schema(description = "备注")
        String remark,
        /* 激活过期时间 */
        @Schema(description = "激活过期时间")
        LocalDateTime activationExpired,
        /* 激活时间 */
        @Schema(description = "激活时间")
        LocalDateTime activationDate,
        /* 所属部门ID */
        @Schema(description = "所属部门ID")
        UUID deptId,
        /* 所属部门名称 */
        @Schema(description = "所属部门名称")
        String deptName,
        /* 职位ID */
        @Schema(description = "职位ID")
        UUID positionId,
        /* 职位名称 */
        @Schema(description = "职位名称")
        String positionName,
        /* 真实姓名 */
        @Schema(description = "真实姓名")
        String realName,
        /* 是否部门主管：1是，0否 */
        @Schema(description = "是否部门主管：1是，0否")
        Integer isDeptLeader,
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
