package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import com.ruanzh.sys.entity.SysLoginLog;

/**
 * SysLoginLogUpdateDto 登录日志更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysLoginLogUpdateDto(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 账号ID */
        @Schema(description = "账号ID")
        Long accountId,
        /* 登录账号 */
        @NotBlank
        @Size(max = 64)
        @Schema(description = "登录账号")
        String loginName,
        /* 登录IP */
        @Size(max = 50)
        @Schema(description = "登录IP")
        String loginIp,
        /* 登录时间 */
        @Schema(description = "登录时间")
        LocalDateTime loginTime,
        /* 登录状态 */
        @NotNull
        @Schema(description = "登录状态")
        Integer status,
        /* 描述信息 */
        @Size(max = 126)
        @Schema(description = "描述信息")
        String message,
        /* 用户代理 */
        @Size(max = 500)
        @Schema(description = "用户代理")
        String userAgent,
        /* 修改时间 */
        @Schema(description = "修改时间")
        LocalDateTime modified,
        /* 修改者 */
        @Schema(description = "修改者")
        Long modifiedBy
) {
    public SysLoginLog toEntity() {
        SysLoginLog entity = new SysLoginLog();
        entity.setId(id());
        entity.setAccountId(accountId());
        entity.setLoginName(loginName());
        entity.setLoginIp(loginIp());
        entity.setLoginTime(loginTime());
        entity.setStatus(status());
        entity.setMessage(message());
        entity.setUserAgent(userAgent());
        entity.setModified(modified());
        entity.setModifiedBy(modifiedBy());
        return entity;
    }
}