package com.ruanzh.sys.com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * SysLoginLogVO 登录日志视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysLoginLogVO 登录日志视图对象")
public record SysLoginLogVO(
    /* 主键 */
    @Schema(description = "主键")
    Long id,
    /* 账号ID */
    @Schema(description = "账号ID")
    Long accountId,
    /* 登录账号 */
    @Schema(description = "登录账号")
    String loginName,
    /* 登录IP */
    @Schema(description = "登录IP")
    String loginIp,
    /* 登录时间 */
    @Schema(description = "登录时间")
    LocalDateTime loginTime,
    /* 登录状态 */
    @Schema(description = "登录状态")
    Integer status,
    /* 描述信息 */
    @Schema(description = "描述信息")
    String message,
    /* 用户代理 */
    @Schema(description = "用户代理")
    String userAgent,
    /* 修改时间 */
    @Schema(description = "修改时间")
    LocalDateTime modified,
    /* 修改者 */
    @Schema(description = "修改者")
    Long modifiedBy
) {
}