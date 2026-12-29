package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 项目视图对象（{@code pm_project}，响应不暴露 deleted/delete_time）。
 *
 * @param id         项目 ID（UUID v7）
 * @param key        项目 KEY（工作项编号前缀，如 PROJ）
 * @param name       项目名称
 * @param description 项目描述
 * @param repoUrl    代码仓库地址指针
 * @param baseBranch 默认基线分支
 * @param created    创建时间
 * @param createdBy  创建人
 * @param updated    更新时间
 * @param updatedBy  更新人
 * @param version    乐观锁版本
 * @param memberCount 项目成员数（列表/详情聚合填充）
 * @param taskCount  项目任务数（列表/详情聚合填充）
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "项目视图对象")
public record PmProjectVO(
        @Schema(description = "项目ID") UUID id,
        @Schema(description = "项目KEY（工作项编号前缀）") String key,
        @Schema(description = "项目名称") String name,
        @Schema(description = "项目描述") String description,
        @Schema(description = "代码仓库地址指针") String repoUrl,
        @Schema(description = "默认基线分支") String baseBranch,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version,
        @Schema(description = "项目成员数") Integer memberCount,
        @Schema(description = "项目任务数") Integer taskCount) {
}
