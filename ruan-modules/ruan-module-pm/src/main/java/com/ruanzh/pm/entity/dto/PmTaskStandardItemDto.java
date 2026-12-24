package com.ruanzh.pm.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 任务创建时的初始验收标准项（{@code standards[]}，PM 技术设计 §4.2）。
 *
 * @param content 验收条件描述（必填）
 * @param cases   测试案例（可空；绑定该验收标准）
 * @author ruanzh
 * @since 1.0
 */
public record PmTaskStandardItemDto(
        @NotBlank(message = "验收标准内容不能为空")
        @Size(max = 1000, message = "验收标准内容长度不能超过 1000")
        @Schema(description = "验收条件描述")
        String content,
        @Valid
        @Schema(description = "测试案例")
        List<PmTaskCaseItemDto> cases) {
}
