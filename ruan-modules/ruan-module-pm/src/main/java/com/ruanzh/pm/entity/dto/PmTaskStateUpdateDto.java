package com.ruanzh.pm.entity.dto;

import com.ruanzh.pm.constant.PmStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 修改项目覆盖状态请求体（{@code PUT /api/pm/task-state/{id}}，
 * 项目域 {@code pm:project:update} 或系统域 {@code pm:project:manage}）。
 *
 * <p>仅允许改项目覆盖行的 {@code name/color/category/sortOrder}（{@code code} 不可改）；全局模板行不可改
 * （400）；{@code version} 必填乐观锁版本（命中 0 行 → 409）。</p>
 *
 * @param version   乐观锁版本（必填）
 * @param name      显示名
 * @param color     显示色（可空）
 * @param category  语义分类：todo|active|done
 * @param sortOrder 显示顺序（可空，不传保持原值）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskStateUpdateDto(
        @NotNull(message = "版本号不能为空")
        @Schema(description = "乐观锁版本")
        Long version,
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
        @Schema(description = "显示顺序（不传保持原值）")
        Integer sortOrder) {
}
