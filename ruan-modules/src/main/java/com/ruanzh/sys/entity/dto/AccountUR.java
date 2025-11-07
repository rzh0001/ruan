package com.ruanzh.sys.entity.dto;

import com.ruanzh.sys.entity.Account;
import io.github.linpeilie.annotations.AutoMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * AccountUR 用户更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = Account.class, reverseConvertGenerate = false)
public record AccountUR(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 登录账号 */
        @NotBlank
        @Schema(description = "登录账号")
        String loginName,
        /* 密码 */
        @NotBlank
        @Schema(description = "密码")
        String password,
        /* 账户类型 */
        @NotNull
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
        @NotNull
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
        LocalDateTime activationExpired
) {
}