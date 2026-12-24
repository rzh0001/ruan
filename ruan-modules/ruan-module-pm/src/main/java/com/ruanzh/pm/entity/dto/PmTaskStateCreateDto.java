package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 新增/覆盖项目状态请求体（{@code POST /api/pm/project/{projectId}/statuses}，
 * 项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}）。
 *
 * <p>「同名 code 覆盖全局模板」= 用该 code 建立项目覆盖行（不改全局模板行）；code 已存在于项目覆盖行时
 * 返回 409。项目内新增状态同样走本接口（code 不在全局模板内）。</p>
 *
 * @param code      状态 code（项目内唯一；全局模板同 code 即覆盖）
 * @param name      显示名
 * @param color     显示色（可空）
 * @param category  语义分类：todo|active|done
 * @param sortOrder 显示顺序（可空，默认 0）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskStateCreateDto(
        @NotBlank(message = "状态code不能为空")
        @Size(max = 32, message = "状态code长度不能超过 32")
        @Pattern(regexp = "[A-Za-z][A-Za-z0-9_-]*", message = "状态code须以字母开头，只能包含字母、数字、下划线与连字符")
        @Schema(description = "状态code")
        String code,
        @NotBlank(message = "状态名称不能为空")
        @Size(max = 64, message = "状态名称长度不能超过 64")
        @Schema(description = "显示名")
        String name,
        @Size(max = 32, message = "状态颜色长度不能超过 32")
        @Schema(description = "显示色")
        String color,
        @NotBlank(message = "状态分类不能为空")
        @Pattern(regexp = PmStatus.STATE_CATEGORY_REGEX, message = "状态分类只能是 todo、active 或 done")
        @Schema(description = "语义分类：todo|active|done")
        String category,
        @Schema(description = "显示顺序（默认 0）")
        Integer sortOrder) {
}
