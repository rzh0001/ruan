package com.ruanzh.sys.com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * SysAccountVO 用户视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysAccountVO 用户视图对象")
public record SysAccountVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* 登录账号 */
    @Schema(description = "登录账号")
    String loginName,
    /* 密码 */
    @Schema(description = "密码")
    String password,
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
    /* 激活链接 */
    @Schema(description = "激活链接")
    String activationToken,
    /* 过期时间 */
    @Schema(description = "过期时间")
    LocalDateTime activationExpired,
    /* 激活时间 */
    @Schema(description = "激活时间")
    LocalDateTime activationDate,
    /* 所属部门ID */
    @Schema(description = "所属部门ID")
    Long deptId,
    /* 职位ID */
    @Schema(description = "职位ID")
    Long positionId,
    /* 真实姓名 */
    @Schema(description = "真实姓名")
    String realName,
    /* 是否部门主管：1是，0否 */
    @Schema(description = "是否部门主管：1是，0否")
    Integer isDeptLeader
) {
}