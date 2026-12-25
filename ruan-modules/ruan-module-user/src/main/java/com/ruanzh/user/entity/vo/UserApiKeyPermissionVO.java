package com.ruanzh.user.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * API Key 可选接口权限项（来自 {@code sys_permission} + 账户实际权限交集，UI 勾选列表数据源）。
 *
 * @param code        三段式权限码（来自 {@code sys_permission.permission_code}）
 * @param name        中文名称（来自 {@code sys_permission.permission_name}）
 * @param description 中文描述（来自 {@code sys_permission.description}）
 * @param domain      权限域：{@code system}=系统域准入码，{@code project}=项目域动作码
 * @param module      所属模块（来自 {@code sys_permission.permission_code} 的模块段）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "API Key 账户可达接口权限项")
public record UserApiKeyPermissionVO(
        @Schema(description = "三段式权限码") String code,
        @Schema(description = "中文名称") String name,
        @Schema(description = "中文描述") String description,
        @Schema(description = "权限域：system/project") String domain,
        @Schema(description = "所属模块") String module) {
}
