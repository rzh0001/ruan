package com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务运行状态视图对象：操作系统、JVM、内存、磁盘与 CPU 概览。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "服务运行状态")
public record ServerMonitorVO(
        @Schema(description = "操作系统名称") String osName,
        @Schema(description = "操作系统架构") String osArch,
        @Schema(description = "操作系统版本") String osVersion,
        @Schema(description = "Java 版本") String javaVersion,
        @Schema(description = "Java 供应商") String javaVendor,
        @Schema(description = "CPU 核心数") int cpuCores,
        @Schema(description = "系统 CPU 使用率（0-100）") double systemCpuLoad,
        @Schema(description = "JVM 进程 CPU 使用率（0-100）") double processCpuLoad,
        @Schema(description = "JVM 堆内存总量（MB）") long jvmTotalMemoryMb,
        @Schema(description = "JVM 堆内存已用（MB）") long jvmUsedMemoryMb,
        @Schema(description = "JVM 堆内存最大值（MB）") long jvmMaxMemoryMb,
        @Schema(description = "JVM 堆内存使用率（0-100）") double jvmMemoryUsage,
        @Schema(description = "系统物理内存总量（GB）") long systemTotalMemoryGb,
        @Schema(description = "系统可用物理内存（GB）") long systemFreeMemoryGb,
        @Schema(description = "系统内存使用率（0-100）") double systemMemoryUsage,
        @Schema(description = "磁盘总空间（GB）") long diskTotalGb,
        @Schema(description = "磁盘可用空间（GB）") long diskFreeGb,
        @Schema(description = "磁盘使用率（0-100）") double diskUsage,
        @Schema(description = "JVM 启动时间（毫秒时间戳）") long startTime,
        @Schema(description = "JVM 已运行时长（秒）") long uptimeSeconds
) {
}
