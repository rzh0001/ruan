package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * 任务详情/上下文里的项目基础信息（名称、key、代码定位指针 repoUrl/baseBranch）。
 *
 * @param id         项目 ID
 * @param key        项目 KEY（工作项编号前缀，如 PROJ）
 * @param name       项目名称
 * @param repoUrl    代码仓库地址指针
 * @param baseBranch 默认基线分支
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "项目基础信息（任务详情/上下文内嵌）")
public record PmProjectBriefVO(
        @Schema(description = "项目ID") UUID id,
        @Schema(description = "项目KEY（工作项编号前缀）") String key,
        @Schema(description = "项目名称") String name,
        @Schema(description = "代码仓库地址指针") String repoUrl,
        @Schema(description = "默认基线分支") String baseBranch) {
}
