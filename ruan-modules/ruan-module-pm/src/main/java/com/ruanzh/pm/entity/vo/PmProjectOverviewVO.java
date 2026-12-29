package com.ruanzh.pm.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

/**
 * 项目概览统计视图对象（{@code GET /api/pm/project/{projectId}/overview}）。
 *
 * <p>统计口径：</p>
 * <ul>
 *     <li>{@code taskTotal}：项目未删除任务总数；</li>
 *     <li>{@code inProgress}：状态语义分类 {@code category=active} 的任务数之和（状态字典项目级动态配置）；</li>
 *     <li>{@code pendingVerify}：状态 {@code code=verifying} 的任务数（内置验收中状态，项目覆盖改名后按覆盖名展示）；</li>
 *     <li>{@code done}：状态语义分类 {@code category=done} 的任务数之和；</li>
 *     <li>{@code badCaseOpen}：项目内 {@code status=open} 的 Bad Case 数；</li>
 *     <li>{@code statusCounts}：项目生效状态字典顺序的全量状态计数（含 0 计数状态；字典外的历史状态 code 追加在后）；</li>
 *     <li>{@code completedTrend}：近 7 天（含今天，按日升序）任务状态流转到 {@code category=done} 的次数，来源
 *         {@code pm_task_activity}（{@code operation=edit}、metadata 含 {@code field=status} 的 {@code to} 状态）。</li>
 * </ul>
 *
 * @param projectId       项目 ID
 * @param taskTotal       任务总数
 * @param inProgress      进行中任务数（category=active 汇总）
 * @param pendingVerify   待验收任务数（code=verifying）
 * @param done            已完成任务数（category=done 汇总）
 * @param badCaseOpen     待处理 Bad Case 数（status=open）
 * @param statusCounts    各状态任务数
 * @param completedTrend  近 7 天完成趋势
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "项目概览统计视图对象")
public record PmProjectOverviewVO(
        @Schema(description = "项目ID") UUID projectId,
        @Schema(description = "任务总数") int taskTotal,
        @Schema(description = "进行中任务数（category=active）") int inProgress,
        @Schema(description = "待验收任务数（code=verifying）") int pendingVerify,
        @Schema(description = "已完成任务数（category=done）") int done,
        @Schema(description = "待处理 Bad Case 数（status=open）") int badCaseOpen,
        @Schema(description = "各状态任务数（按项目生效状态字典顺序）") List<StatusCount> statusCounts,
        @Schema(description = "近 7 天完成趋势（含今天，按日升序）") List<TrendPoint> completedTrend) {

    /**
     * 状态计数项（名称/颜色/分类来自项目生效状态字典）。
     *
     * @param code     状态 code
     * @param name     状态显示名
     * @param color    状态显示色
     * @param category 状态语义分类：todo|active|done
     * @param count    任务数
     */
    @Schema(description = "状态计数项")
    public record StatusCount(
            @Schema(description = "状态code") String code,
            @Schema(description = "状态显示名") String name,
            @Schema(description = "状态显示色") String color,
            @Schema(description = "状态语义分类：todo|active|done") String category,
            @Schema(description = "任务数") int count) {
    }

    /**
     * 趋势点（按日）。
     *
     * @param date  日期（yyyy-MM-dd）
     * @param count 当日完成次数
     */
    @Schema(description = "趋势点")
    public record TrendPoint(
            @Schema(description = "日期（yyyy-MM-dd）") String date,
            @Schema(description = "当日完成次数") int count) {
    }
}
