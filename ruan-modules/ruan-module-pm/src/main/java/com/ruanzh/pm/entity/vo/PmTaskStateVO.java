package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 任务状态字典视图对象（{@code pm_task_state}，生效状态列表项：全局模板行或被项目覆盖行替换后的行）。
 *
 * <p>{@code projectId == null} 表示该项来自全局模板（未项目覆盖，向 PUT/DELETE 传该 id 会被拒）；
 * 非 null 表示项目覆盖/新增行（可 PUT/DELETE 维护）。</p>
 *
 * @param id         状态 ID（UUID v7）
 * @param projectId  所属项目：null=全局模板；非 null=项目覆盖/新增
 * @param code       状态 code
 * @param name       显示名
 * @param color      显示色
 * @param category   语义分类：todo|active|done
 * @param sortOrder  显示顺序
 * @param created    创建时间
 * @param createdBy  创建人
 * @param updated    更新时间
 * @param updatedBy  更新人
 * @param version    乐观锁版本
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "任务状态字典视图对象")
public record PmTaskStateVO(
        @Schema(description = "状态ID") UUID id,
        @Schema(description = "所属项目：null=全局模板") UUID projectId,
        @Schema(description = "状态code") String code,
        @Schema(description = "显示名") String name,
        @Schema(description = "显示色") String color,
        @Schema(description = "语义分类：todo|active|done") String category,
        @Schema(description = "显示顺序") Integer sortOrder,
        @Schema(description = "创建时间") LocalDateTime created,
        @Schema(description = "创建人") UUID createdBy,
        @Schema(description = "更新时间") LocalDateTime updated,
        @Schema(description = "更新人") UUID updatedBy,
        @Schema(description = "乐观锁版本") Long version) {
}
