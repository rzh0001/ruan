package com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 密码强度策略视图对象，供前端在输入密码时实时校验。
 *
 * 字段与 {@code security.password.*} 配置一一对应，由后端读取运行时配置下发，
 * 避免前端写死阈值导致与服务端校验不一致。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "密码强度策略（供前端实时校验）")
public record PasswordPolicyVO(
        @Schema(description = "最小长度")
        int minLength,
        @Schema(description = "最大长度")
        int maxLength,
        @Schema(description = "是否必须包含大写字母")
        boolean requireUpper,
        @Schema(description = "是否必须包含小写字母")
        boolean requireLower,
        @Schema(description = "是否必须包含数字")
        boolean requireDigit,
        @Schema(description = "是否必须包含特殊字符")
        boolean requireSpecial,
        @Schema(description = "密码有效期天数，0 表示永不过期")
        int expireDays,
        @Schema(description = "禁止重复的历史密码条数，0 表示不校验")
        int historyCount,
        @Schema(description = "是否开放自助注册")
        boolean registerEnabled
) {
}
