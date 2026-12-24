package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 任务创建时的初始测试案例项（挂在某条验收标准下的 {@code cases[]}）。
 *
 * @param content 测试案例描述（必填）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskCaseItemDto(
        @NotBlank(message = "测试案例内容不能为空")
        @Size(max = 1000, message = "测试案例内容长度不能超过 1000")
        @Schema(description = "测试案例描述")
        String content) {
}
