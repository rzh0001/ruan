package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 创建项目请求体（{@code POST /api/pm/project}，系统域 {@code pm:project:create}）。
 *
 * @param key         项目 KEY（工作项编号前缀，如 PROJ；1-16 位字母/数字，项目内唯一）
 * @param name        项目名称
 * @param description 项目描述（可空）
 * @param repoUrl     代码仓库地址指针（可空，平台不托管代码）
 * @param baseBranch  默认基线分支（可空，如 master）
 * @author ruanzh
 * @since 1.0
 */
public record PmProjectCreateDto(
        @NotBlank(message = "项目KEY不能为空")
        @Size(max = 16, message = "项目KEY长度不能超过 16")
        @Pattern(regexp = "[A-Za-z0-9]+", message = "项目KEY只能包含字母与数字")
        @Schema(description = "项目KEY（工作项编号前缀，如 PROJ）")
        String key,
        @NotBlank(message = "项目名称不能为空")
        @Size(max = 200, message = "项目名称长度不能超过 200")
        @Schema(description = "项目名称")
        String name,
        @Size(max = 5000, message = "项目描述长度不能超过 5000")
        @Schema(description = "项目描述")
        String description,
        @Size(max = 500, message = "仓库地址长度不能超过 500")
        @Schema(description = "代码仓库地址指针")
        String repoUrl,
        @Size(max = 100, message = "基线分支长度不能超过 100")
        @Schema(description = "默认基线分支")
        String baseBranch) {
}
